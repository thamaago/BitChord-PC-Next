package com.music.bitchord.desktop

import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.WRITE
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.prefs.Preferences

/** Three copy-on-write slots: one active, one previous, one safe staging slot. */
internal object DesktopPreferenceChunks {
    private const val CHUNK_SIZE = Preferences.MAX_VALUE_LENGTH / 2
    private const val META = "bc.v2.m."
    private const val DATA = "bc.v2.d."
    private val locks = ConcurrentHashMap<String, Any>()
    private val held = ThreadLocal.withInitial { mutableSetOf<String>() }
    @Volatile var onFailure: (() -> Unit)? = null
    private data class Ref(val slot: Int, val count: Int, val hash: String) {
        override fun toString() = "$slot:$count:$hash"
    }
    private data class Manifest(val current: Ref?, val previous: Ref?)
    private fun hash(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    private fun id(key: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(hash(key))
    private fun checksum(value: String) = hash(value).joinToString("") { "%02x".format(it) }
    private fun meta(key: String) = META + id(key)
    private fun chunk(key: String, slot: Int, index: Int) = "$DATA${id(key)}.$slot.$index"
    private fun encodedKey(key: String) = Base64.getUrlEncoder().withoutPadding().encodeToString(key.toByteArray(Charsets.UTF_8))

    /** JVM and OS locks cover a complete logical operation, including other app instances. */
    fun <T> exclusive(preferences: Preferences, action: () -> T): T {
        val node = preferences.absolutePath()
        return synchronized(locks.getOrPut(node) { Any() }) {
            if (node in held.get()) return@synchronized action()
            val directory = Path.of(System.getProperty("java.io.tmpdir"), "bitchord-preference-locks")
            Files.createDirectories(directory)
            FileChannel.open(directory.resolve(id(node) + ".lock"), CREATE, WRITE).use { channel ->
                channel.lock().use {
                    preferences.sync() // Refresh another JVM's publication before choosing a staging slot.
                    held.get().add(node)
                    try { action() } finally { held.get().remove(node) }
                }
            }
        }
    }

    fun read(preferences: Preferences, key: String): String? = exclusive(preferences) { readUnlocked(preferences, key) }

    private fun parseRef(value: String): Ref? {
        if (value == "-") return null
        val parts = value.split(':')
        require(parts.size == 3 && parts[0] in listOf("0", "1", "2")) { "Invalid preference generation" }
        val count = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: error("Invalid preference length")
        require(parts[2].matches(Regex("[a-f0-9]{64}"))) { "Invalid preference checksum" }
        return Ref(parts[0].toInt(), count, parts[2])
    }

    private fun manifest(key: String, raw: String): Manifest {
        val parts = raw.split('|')
        require(parts.size == 4 && parts[0] == "2" && parts[1] == encodedKey(key)) { "Invalid preference manifest" }
        return Manifest(parseRef(parts[2]), parseRef(parts[3]))
    }

    private fun value(preferences: Preferences, key: String, ref: Ref): String? {
        // A damaged count cannot cause an unbounded loop over missing chunks.
        if (preferences.get(chunk(key, ref.slot, ref.count - 1), null) == null) return null
        val text = StringBuilder()
        repeat(ref.count) { text.append(preferences.get(chunk(key, ref.slot, it), null) ?: return null) }
        return text.toString().takeIf { checksum(it) == ref.hash }
    }

    private fun legacy(preferences: Preferences, key: String): String? {
        val first = preferences.get("$key.0", null) ?: return preferences.get(key, null)
        return buildString {
            append(first)
            var index = 1
            while (true) { append(preferences.get("$key.${index++}", null) ?: break) }
        }
    }

    private fun readUnlocked(preferences: Preferences, key: String): String? {
        val raw = preferences.get(meta(key), null) ?: return legacy(preferences, key)
        val state = manifest(key, raw)
        val current = state.current ?: return null // Durable tombstone: never resurrect legacy data.
        return value(preferences, key, current)
            ?: state.previous?.let { value(preferences, key, it) }
            ?: error("Preference '$key' has no intact generation")
    }

    private fun stage(preferences: Preferences, key: String, slot: Int, text: String): Ref {
        val chunks = text.chunked(CHUNK_SIZE).ifEmpty { listOf("") }
        chunks.forEachIndexed { index, part -> preferences.put(chunk(key, slot, index), part) }
        val prefix = "$DATA${id(key)}.$slot."
        preferences.keys().filter { it.startsWith(prefix) && (it.removePrefix(prefix).toIntOrNull() ?: -1) >= chunks.size }
            .forEach(preferences::remove)
        preferences.flush() // Complete generation is durable before the manifest can point at it.
        return Ref(slot, chunks.size, checksum(text))
    }

    private fun publish(preferences: Preferences, key: String, state: Manifest) {
        val name = meta(key)
        val old = preferences.get(name, null)
        try {
            preferences.put(name, "2|${encodedKey(key)}|${state.current ?: "-"}|${state.previous ?: "-"}")
            preferences.flush()
        } catch (failure: Exception) {
            try {
                if (old == null) preferences.remove(name) else preferences.put(name, old)
                preferences.flush()
            } catch (rollback: Exception) { failure.addSuppressed(rollback) }
            throw failure
        }
    }

    private fun <T> mutation(preferences: Preferences, action: () -> T): T = try {
        exclusive(preferences, action)
    } catch (failure: Exception) {
        runCatching { onFailure?.invoke() }
        throw failure
    }

    fun write(preferences: Preferences, key: String, value: String) = mutation(preferences) {
        require(key.length <= Preferences.MAX_KEY_LENGTH && '\u0000' !in key && !isInternalKey(key)) { "Invalid preference key" }
        val raw = preferences.get(meta(key), null)
        val state = raw?.let { manifest(key, it) }
        val previous = state?.current?.takeIf { value(preferences, key, it) != null }
            ?: state?.previous?.takeIf { value(preferences, key, it) != null }
            ?: if (raw == null) legacy(preferences, key)?.let { stage(preferences, key, 1, it) } else null
        val occupied = setOfNotNull(state?.current?.slot, state?.previous?.slot, previous?.slot)
        val slot = (0..2).first { it !in occupied }
        val cleaned = value.filterNot { it < ' ' && it != '\t' && it != '\n' && it != '\r' }
        val next = stage(preferences, key, slot, cleaned)
        publish(preferences, key, Manifest(next, previous))
        // Retire plaintext/unchunked legacy forms only after durable publication.
        removeLegacy(preferences, key)
        preferences.flush()
    }

    private fun removeLegacy(preferences: Preferences, key: String) {
        preferences.remove(key)
        var index = 0
        while (preferences.get("$key.$index", null) != null) preferences.remove("$key.${index++}")
    }

    fun remove(preferences: Preferences, key: String) = mutation(preferences) {
        require(key.length <= Preferences.MAX_KEY_LENGTH && '\u0000' !in key && !isInternalKey(key)) { "Invalid preference key" }
        publish(preferences, key, Manifest(null, null))
        removeLegacy(preferences, key)
        val prefix = "$DATA${id(key)}."
        preferences.keys().filter { it.startsWith(prefix) }.forEach(preferences::remove)
        preferences.flush()
    }

    fun isInternalKey(key: String) = key.startsWith(META) || key.startsWith(DATA)

    /** Logical values only: backup must never expose hashed credential chunk keys. */
    fun snapshot(preferences: Preferences): Map<String, String> = exclusive(preferences) {
        val keys = preferences.keys().toList()
        val logical = keys.filterNot(::isInternalKey).map { key ->
            val base = key.replace(Regex("\\.\\d+$"), "")
            if (preferences.get("$base.0", null) != null) base else key
        }.toMutableSet()
        keys.filter { it.startsWith(META) }.forEach { name ->
            val parts = preferences.get(name, "").split('|')
            require(parts.size == 4) { "Invalid preference manifest" }
            val key = String(Base64.getUrlDecoder().decode(parts[1]), Charsets.UTF_8)
            require(meta(key) == name) { "Preference key mismatch" }
            logical += key
        }
        logical.mapNotNull { key -> readUnlocked(preferences, key)?.let { key to it } }.toMap()
    }
}
