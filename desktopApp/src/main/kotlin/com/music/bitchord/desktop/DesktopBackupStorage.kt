package com.music.bitchord.desktop

import kotlinx.serialization.json.*
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.time.Instant
import java.util.UUID
import java.util.prefs.Preferences

/** Restore runs before application services start, so stale in-memory state cannot overwrite it. */
internal object DesktopBackupStorage {
    private const val UNDO = "restore_undo_v1"
    private const val PENDING = "restore_pending_v1"
    private const val MAX_BYTES = 32L * 1024 * 1024
    private val json = Json { prettyPrint = true }

    private fun settings(preferences: Preferences) = DesktopPreferenceChunks.snapshot(preferences).filterKeys(::isBackupPreference)
    private fun encode(values: Map<String, String>) = JsonObject(values.toSortedMap().mapValues { JsonPrimitive(it.value) }).toString()

    fun export(preferences: Preferences, directory: File): File {
        val document = buildJsonObject {
            put("app", "BitChord")
            put("format", 2)
            put("exportedAt", Instant.now().toString())
            put("settings", json.parseToJsonElement(encode(settings(preferences))))
        }
        val bytes = json.encodeToString(JsonObject.serializer(), document).toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BYTES) { "Backup exceeds 32 MiB" }
        val target = directory.toPath().resolve("BitChord-settings-${System.currentTimeMillis()}-${UUID.randomUUID()}.json")
        val temporary = Files.createTempFile(directory.toPath(), ".bitchord-backup-", ".tmp")
        try {
            FileOutputStream(temporary.toFile()).use { stream ->
                stream.write(bytes)
                stream.fd.sync()
            }
            // No non-atomic fallback: an unsupported filesystem reports failure rather than a partial backup.
            Files.move(temporary, target, ATOMIC_MOVE)
            return target.toFile()
        } finally { Files.deleteIfExists(temporary) }
    }

    fun read(file: File): Map<String, String> {
        val bytes = file.inputStream().use { it.readNBytes(MAX_BYTES.toInt() + 1) }
        require(bytes.size <= MAX_BYTES) { "Backup exceeds 32 MiB" }
        return parse(bytes.toString(Charsets.UTF_8))
    }

    fun parse(text: String): Map<String, String> {
        require(text.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) { "Backup exceeds 32 MiB" }
        val document = json.parseToJsonElement(text) as? JsonObject ?: error("Invalid backup document")
        require(document["app"]?.jsonPrimitive?.content == "BitChord") { "This is not a BitChord backup" }
        val format = document["format"]?.jsonPrimitive?.intOrNull
        require(format == 1 || format == 2) { "Unsupported backup format" }
        val raw = decodeSettings(document["settings"] as? JsonObject ?: error("Missing backup settings"))
        if (format == 2) return raw.filterKeys(::isBackupPreference)
        // Format 1 exported physical legacy chunks. Reject holes instead of silently truncating values.
        val output = raw.filterKeys { !it.matches(Regex(".*\\.\\d+$")) }.toMutableMap()
        raw.keys.filter { it.endsWith(".0") }.forEach { first ->
            val key = first.dropLast(2)
            val chunks = raw.filterKeys { it.startsWith("$key.") && it.removePrefix("$key.").toIntOrNull() != null }
            require((0 until chunks.size).all { "$key.$it" in chunks }) { "Incomplete backup chunks: $key" }
            output[key] = (0 until chunks.size).joinToString("") { raw.getValue("$key.$it") }
        }
        require(raw.keys.filter { it.matches(Regex(".*\\.\\d+$")) }.all { "${it.substringBeforeLast('.')}.0" in raw }) { "Incomplete backup chunks" }
        return output.filterKeys(::isBackupPreference)
    }

    private fun decodeSettings(values: JsonObject): Map<String, String> = values.mapValues { (key, value) ->
        require(key.isNotEmpty() && key.length <= Preferences.MAX_KEY_LENGTH && '\u0000' !in key && !DesktopPreferenceChunks.isInternalKey(key)) { "Invalid backup key" }
        require(value is JsonPrimitive && value.isString) { "Backup values must be strings" }
        value.content
    }

    /** Durable request only. The caller closes the app; application of settings happens at next startup. */
    fun schedule(preferences: Preferences, values: Map<String, String>) {
        val validated = decodeSettings(json.parseToJsonElement(encode(values)).jsonObject).filterKeys(::isBackupPreference)
        DesktopPreferenceChunks.write(preferences, PENDING, encode(validated))
    }

    private fun stored(preferences: Preferences, key: String) = DesktopPreferenceChunks.read(preferences, key)
        ?.let { decodeSettings(json.parseToJsonElement(it).jsonObject).filterKeys(::isBackupPreference) }

    private fun replace(preferences: Preferences, values: Map<String, String>) {
        (settings(preferences).keys - values.keys).forEach { DesktopPreferenceChunks.remove(preferences, it) }
        values.forEach { (key, value) -> DesktopPreferenceChunks.write(preferences, key, value) }
    }

    /** Never discard an undo journal until its original settings have been restored successfully. */
    fun cancelPendingRestore(preferences: Preferences) = DesktopPreferenceChunks.exclusive(preferences) {
        stored(preferences, UNDO)?.let { replace(preferences, it) }
        // If interrupted here, startup can repeat rollback without reapplying the canceled backup.
        DesktopPreferenceChunks.remove(preferences, PENDING)
        DesktopPreferenceChunks.remove(preferences, UNDO)
    }

    fun recover(preferences: Preferences) = DesktopPreferenceChunks.exclusive(preferences) {
        stored(preferences, UNDO)?.let { previous ->
            replace(preferences, previous)
            DesktopPreferenceChunks.remove(preferences, UNDO)
        }
        val pending = stored(preferences, PENDING) ?: return@exclusive
        val previous = settings(preferences)
        DesktopPreferenceChunks.write(preferences, UNDO, encode(previous))
        try {
            replace(preferences, pending)
        } catch (failure: Exception) {
            try {
                replace(preferences, previous)
                DesktopPreferenceChunks.remove(preferences, UNDO)
            } catch (rollback: Exception) { failure.addSuppressed(rollback) }
            throw failure
        }
        // Commit failures stop startup. Recovery then uses the durable journal or reapplies the
        // idempotent pending snapshot; never attempt an unjournaled rollback after commit.
        DesktopPreferenceChunks.remove(preferences, UNDO)
        DesktopPreferenceChunks.remove(preferences, PENDING)
    }
}
