package com.music.bitchord.data.stats

import android.content.Context
import android.net.Uri
import com.music.bitchord.BuildConfig
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.SearchHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * The whole of what this app knows about you, as one JSON file you own.
 *
 * Two errands, and they are the same errand: moving to a new phone, and being
 * able to see what is being kept. Everything Replay counts lives only on this
 * device, which is the point of it — and the flip side of that is that a factory
 * reset takes it with no way back, so there has to be a way out.
 *
 * ## What is in it
 *
 * Every preference except credentials (see [AppSettings.exportPrefs]), and every
 * month of listening. Not the audio cache, the downloads or the artwork: those
 * are megabytes that re-fetch themselves, and a backup that is mostly cache is
 * one nobody keeps.
 *
 * ## Typed values rather than a JSON object
 *
 * Preferences come off Android as `Map<String, Any?>` and go back the same way,
 * where the *type* decides which `put` is called. Written as plain JSON, `0.5`
 * comes back a Double and lands in a Float preference as a class-cast crash the
 * first time it is read — weeks later, in a settings screen, with nothing
 * pointing at the import. So each value carries its type and is parsed back into
 * exactly the type it left as, and anything unrecognised is skipped rather than
 * guessed at.
 */
object Backup {

    private val operations = Mutex()

    private fun journal(context: Context) = RestoreJournal(
        java.io.File(context.noBackupFilesDir, "restore-undo.json"), ::syncDirectory,
    )

    /** Called before AppSettings/Replay initialization; failure leaves the journal intact. */
    internal fun recoverPending(context: Context) {
        journal(context).recover { previous ->
            val file = parseBackup(previous.decodeToString())
            ListeningStats.importAll(file.listening)
            AppSettings.recoverPrefs(context, file.settings.mapValues { it.value.decoded() })
        }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    /** A suggested filename, dated so successive exports don't collide. */
    fun suggestedName(): String =
        "bitchord-backup-${DateTimeFormatter.ofPattern("yyyy-MM-dd").format(
            Instant.now().atZone(ZoneId.systemDefault()),
        )}.json"

    /**
     * Writes a backup to [target], a document the user picked.
     *
     * Through the content resolver rather than a [java.io.File] because the
     * destination is wherever they chose — Drive, a USB stick, a folder this app
     * has no path to and no permission for. The picker grants access to that one
     * document and nothing else, which is the correct amount.
     */
    suspend fun exportTo(context: Context, target: Uri): Result<Int> = withContext(Dispatchers.IO) {
        operations.withLock {
            runCatching {
                journal(context).recover { applyBackup(parseBackup(it.decodeToString())) }
                val buckets = ListeningStats.exportAll()
                val file = BackupFile(
                    app = APP_TAG,
                    version = SCHEMA_VERSION,
                    versionName = BuildConfig.VERSION_NAME,
                    exportedAt = Instant.now().toString(),
                    settings = AppSettings.exportPrefs().mapNotNull { (key, value) ->
                        PrefValue.of(value)?.let { key to it }
                    }.toMap(),
                    listening = buckets,
                )
                val text = json.encodeToString(BackupFile.serializer(), file)
                context.contentResolver.openOutputStream(target, "wt")
                    ?.use { it.write(text.toByteArray()) }
                    ?: error("Couldn't open that file for writing")
                buckets.size
            }
        }
    }

    /**
     * Reads [source] and replaces this device's settings and listening with it.
     *
     * Validated before anything is written: a file that isn't one of ours, or is
     * from a schema this build can't read, is refused whole. A half-applied
     * import is worse than a refused one — it leaves settings from two devices
     * mixed together with nothing to say which came from where.
     */
    suspend fun importFrom(context: Context, source: Uri): Result<Summary> = withContext(Dispatchers.IO) {
        operations.withLock {
            runCatching {
                val text = context.contentResolver.openInputStream(source)
                    ?.use { it.readBytes().decodeToString() }
                    ?: error("Couldn't open that file")
                val file = parseBackup(text)
                val journal = journal(context)
                // Resolve an earlier failed rollback before preparing another undo record.
                journal.recover { previous -> applyBackup(parseBackup(previous.decodeToString())) }
                val previousListening = ListeningStats.exportAll()
                val previousSettings = AppSettings.exportPrefs()
                val previous = BackupFile(
                    app = APP_TAG, version = SCHEMA_VERSION,
                    settings = previousSettings.mapNotNull { (key, value) -> PrefValue.of(value)?.let { key to it } }.toMap(),
                    listening = previousListening,
                )
                val undo = json.encodeToString(BackupFile.serializer(), previous)
                parseBackup(undo) // Never publish an undo record this build cannot recover.
                journal.restore(undo.toByteArray(Charsets.UTF_8),
                    publish = { applyBackup(file) },
                    rollback = { applyBackup(parseBackup(it.decodeToString())) },
                )
                Summary(
                    months = file.listening.size,
                    settings = file.settings.size,
                    from = file.versionName,
                    at = file.exportedAt,
                )
            }
        }
    }

    private fun applyBackup(file: BackupFile) {
        ListeningStats.importAll(file.listening)
        AppSettings.importPrefs(file.settings.mapValues { it.value.decoded() })
        SearchHistory.reload()
    }

    /** What an import turned out to contain, for the line shown afterwards. */
    data class Summary(
        val months: Int,
        val settings: Int,
        val from: String,
        val at: String,
    )

    private const val APP_TAG = "bitchord"

    /**
     * Bump when the shape below stops being readable by an older build. A file
     * from a *newer* schema is refused rather than partially read; one from an
     * older supported schema must still carry the explicit app/version and
     * payload fields. Empty data is valid; an unrelated empty object is not.
     */
    private const val SCHEMA_VERSION = 1

    /** Decode and validate the entire document before touching either store. */
    internal fun parseBackup(text: String): BackupFile {
        val file = runCatching { json.decodeFromString(BackupFile.serializer(), text) }
            .getOrElse { error("That doesn't look like a BitChord backup") }
        require(file.app == APP_TAG) { "That backup is from another app" }
        require(file.version in 1..SCHEMA_VERSION) { "Unsupported BitChord backup version" }
        val months = file.listening.map { YearMonth.parse(it.month) }
        require(months.distinct().size == months.size) { "Duplicate listening months" }
        file.listening.forEach { bucket ->
            val month = YearMonth.parse(bucket.month)
            require(bucket.version == 1 && month.toString() == bucket.month) { "Invalid listening month" }
            require(bucket.hours.size == 24 && bucket.hours.all { it >= 0L }) { "Invalid listening hours" }
            require(bucket.days.all { (day, ms) -> day in 1..month.lengthOfMonth() && ms >= 0L }) { "Invalid listening days" }
        }
        file.settings.forEach { (key, preference) ->
            validateBackupPreference(key, preference.decoded())
        }
        return file
    }

    @Serializable
    data class BackupFile(
        val app: String,
        val version: Int,
        /** Which build wrote it — for the reader, not for any logic here. */
        val versionName: String = "",
        val exportedAt: String = "",
        val settings: Map<String, PrefValue>,
        val listening: List<StoredBucket>,
    )

    /** One preference, with the type it has to be restored as. */
    @Serializable
    data class PrefValue(
        val type: String,
        val value: String? = null,
        val values: List<String> = emptyList(),
    ) {
        fun decoded(): Any? = when (type) {
            BOOLEAN -> value?.toBooleanStrictOrNull()
            INT -> value?.toIntOrNull()
            LONG -> value?.toLongOrNull()
            FLOAT -> value?.toFloatOrNull()
            STRING -> value
            STRING_SET -> values.toSet()
            else -> null
        }

        companion object {
            /**
             * Numbers go out as strings on purpose. JSON has one number type and
             * every parser picks its own Kotlin type back off it, which is
             * exactly the ambiguity this whole class exists to remove.
             */
            fun of(value: Any?): PrefValue? = when (value) {
                is Boolean -> PrefValue(BOOLEAN, value.toString())
                is Int -> PrefValue(INT, value.toString())
                is Long -> PrefValue(LONG, value.toString())
                is Float -> PrefValue(FLOAT, value.toString())
                is String -> PrefValue(STRING, value)
                is Set<*> -> PrefValue(STRING_SET, values = value.filterIsInstance<String>())
                else -> null
            }

            private const val BOOLEAN = "bool"
            private const val INT = "int"
            private const val LONG = "long"
            private const val FLOAT = "float"
            private const val STRING = "string"
            private const val STRING_SET = "stringSet"
        }
    }
}
