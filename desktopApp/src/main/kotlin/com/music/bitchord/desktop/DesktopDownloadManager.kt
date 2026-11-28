package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import com.music.bitchord.download.downloadStorageKey
import com.music.bitchord.download.downloadDisplayStem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** Downloads resolved audio into the user's own BitChord folder. */
object DesktopDownloadManager {
    private val activeJobs = ConcurrentHashMap<String, Job>()
    // A retry waits for the cancelled attempt to release its .part file.
    private val transferLocks = Array(64) { Mutex() }

    /** Keeps an interrupted transfer in place and resumes it when the user tries again. */
    suspend fun download(
        song: Song,
        quality: String = DesktopPersistence().string("download_quality", "LOSSLESS"),
        onProgress: (downloaded: Long, total: Long?) -> Unit = { _, _ -> },
    ): Result<Song> {
        val job = currentCoroutineContext()[Job]
        if (job != null) activeJobs[song.videoId] = job
        return try {
            transferLocks[(song.videoId.hashCode() and Int.MAX_VALUE) % transferLocks.size].withLock {
                currentCoroutineContext().ensureActive()
                require(song.localPath == null) { "This track is already local" }
                val stream = DesktopMusicSources.resolve(song, quality, forDownload = true).getOrThrow()
                val directory = Path.of(System.getProperty("user.home"), "Music", "BitChord")
                Files.createDirectories(directory)
                val safeName = downloadDisplayStem(buildString {
                    append(song.artist)
                    append(" - ")
                    append(song.title)
                }.replace(ILLEGAL_FILENAME, "_").trim()).ifBlank { "Track" } +
                    " [${downloadStorageKey(song.videoId)}]"
                // A manifest is an index of the audio, not the audio: fetched as a file it saved a few
                // KB of XML as `.flac`. Its segments are fMP4, so it can only become FLAC or M4A.
                val manifest = DesktopManifestDownload.isManifest(stream)
                val extension = stream.format.fileExtension().let { if (manifest && it != "flac") "m4a" else it }
                val target = directory.resolve("$safeName.$extension")
                val temporary = directory.resolve(".$safeName.$extension.part")
                val resumeMetadata = directory.resolve(".$safeName.$extension.part.meta")
                if (Files.isRegularFile(target) && Files.size(target) > 0L) {
                    return Result.success(song.copy(localUri = target.toUri().toString(), localPath = target.toString()))
                }

                if (manifest) {
                    // Segments are fetched and joined whole, so there is no partial file to resume.
                    Files.deleteIfExists(temporary)
                    Files.newOutputStream(temporary).buffered().use { output ->
                        DesktopManifestDownload.save(
                            stream,
                            extension,
                            output,
                            tempDir = java.io.File(System.getProperty("java.io.tmpdir")),
                            userAgent = DOWNLOAD_USER_AGENT,
                        ) { done, total -> onProgress(done, total) }
                    }
                    check(Files.size(temporary) > 0L) { "Download failed: nothing was sent" }
                    currentCoroutineContext().ensureActive()
                    Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
                    return Result.success(song.copy(localUri = target.toUri().toString(), localPath = target.toString()))
                }

                downloadHttpAudio(
                    stream.url, stream.headers, quality, stream.format.toString(),
                    temporary, resumeMetadata, DOWNLOAD_USER_AGENT, onProgress,
                )
                currentCoroutineContext().ensureActive()
                runCatching {
                    Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                }.getOrElse {
                    Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING)
                }
                runCatching { Files.deleteIfExists(resumeMetadata) }
                Result.success(song.copy(localUri = target.toUri().toString(), localPath = target.toString()))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure)
        } finally {
            if (job != null) activeJobs.remove(song.videoId, job)
        }
    }

    fun cancel(videoId: String) {
        activeJobs[videoId]?.cancel(CancellationException("Download cancelled"))
    }

    /**
     * The file saved for [song], or null when the record has outlived it.
     *
     * A download record is a claim about a folder this app does not own: the listener is expected
     * to manage it with a file manager, so an entry can name a file that has since been moved or
     * deleted. Android checks before it answers for the same reason — without it the player is
     * handed a path that is simply not there and the track refuses to play, saying only "could not
     * open stream".
     */
    fun savedFile(song: Song): Path? {
        val path = song.localPath?.let { runCatching { Path.of(it) }.getOrNull() }
            ?: song.localUri?.takeIf { it.startsWith("file:") }
                ?.let { runCatching { Path.of(URI(it)) }.getOrNull() }
            ?: return null
        return path.takeIf { Files.isRegularFile(it) && runCatching { Files.size(it) > 0 }.getOrDefault(false) }
    }

    /** Whether [song] is really on this computer, rather than merely recorded as being. */
    fun isSaved(song: Song): Boolean = savedFile(song) != null

    /**
     * The records that still name a file, with the rest dropped.
     *
     * A claim that has just been shown to be false is not worth keeping to be shown false again on
     * the next play.
     */
    fun verified(downloads: List<Song>): List<Song> = downloads.filter(::isSaved)

    /** Deletes the file saved for [song]. Returns whether there was one to delete. */
    fun delete(song: Song): Boolean {
        val file = savedFile(song) ?: return false
        return runCatching { Files.deleteIfExists(file) }
            .onFailure { DesktopTrackLog.log("could not delete the download of '${song.title}': ${it.message}") }
            .getOrDefault(false)
    }

    private fun DesktopStreamFormat.fileExtension(): String {
        val codec = codec.orEmpty().substringAfterLast('/').substringBefore(';').lowercase()
        return when (codec) {
            "flac" -> "flac"
            "wav", "wave" -> "wav"
            "alac" -> "m4a"
            "aac" -> "m4a"
            "mp3" -> "mp3"
            "ogg", "opus" -> "ogg"
            "webm" -> "webm"
            else -> "m4a"
        }
    }

    private const val DOWNLOAD_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/141.0.0.0 Safari/537.36"
    private val ILLEGAL_FILENAME = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]")
}
