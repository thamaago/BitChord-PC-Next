package com.music.bitchord.desktop

import com.music.bitchord.download.downloadStorageKey
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/** Only append bytes when the server and local metadata identify the same representation. */
internal suspend fun downloadHttpAudio(
    url: String,
    headers: Map<String, String>,
    quality: String,
    representation: String,
    temporary: Path,
    resumeMetadata: Path,
    userAgent: String,
    onProgress: (Long, Long?) -> Unit,
) {
    val fingerprint = downloadStorageKey(buildString {
        append(url); append('\n'); append(quality); append('\n'); append(representation)
        headers.toSortedMap().forEach { (name, value) -> append('\n'); append(name); append(':'); append(value) }
    })
    val previous = runCatching { Files.readAllLines(resumeMetadata) }.getOrDefault(emptyList())
    val validator = previous.getOrNull(1).orEmpty()
    val canResume = previous.firstOrNull() == fingerprint && validator.isNotBlank() && !validator.startsWith("W/")
    val existing = if (canResume && Files.isRegularFile(temporary)) Files.size(temporary) else 0L
    val connection = URI(url).toURL().openConnection() as? HttpURLConnection
        ?: error("Downloads require an HTTP audio stream")
    connection.connectTimeout = 20_000
    connection.readTimeout = 30_000
    connection.setRequestProperty("User-Agent", userAgent)
    headers.forEach { (name, value) -> connection.setRequestProperty(name, value) }
    if (existing > 0L) {
        connection.setRequestProperty("Range", "bytes=$existing-")
        connection.setRequestProperty("If-Range", validator)
    }
    var expectedSize: Long? = null
    try {
        val status = connection.responseCode
        if (status == 416 && existing > 0L) {
            val remoteSize = connection.getHeaderField("Content-Range")
                ?.let { Regex("bytes \\*/(\\d+)").matchEntire(it.trim()) }
                ?.groupValues?.get(1)?.toLongOrNull()
            if (remoteSize == existing && connection.getHeaderField("ETag") == validator) {
                currentCoroutineContext().ensureActive()
                onProgress(existing, remoteSize)
                return // Complete representation already on disk; caller can publish it.
            }
            // Unproven representation: one clean request, never another identical Range.
            connection.disconnect()
            Files.deleteIfExists(resumeMetadata)
            downloadHttpAudio(url, headers, quality, representation, temporary, resumeMetadata, userAgent, onProgress)
            return
        }
        check(status in 200..299) { "Download failed (HTTP $status)" }
        val append = existing > 0L && status == HttpURLConnection.HTTP_PARTIAL
        if (status == HttpURLConnection.HTTP_PARTIAL) {
            val rangeStart = connection.getHeaderField("Content-Range")
                ?.substringAfter("bytes ")?.substringBefore('-')?.toLongOrNull()
            check(append && rangeStart == existing && connection.getHeaderField("ETag") == validator) {
                "Download server returned a mismatched resume range"
            }
        }
        val offset = if (append) existing else 0L
        val total = connection.getHeaderField("Content-Range")
            ?.substringAfterLast('/')
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
            ?: connection.contentLengthLong.takeIf { it > 0L }?.let { it + offset }
        expectedSize = total
        if (!append) Files.deleteIfExists(temporary)
        Files.writeString(resumeMetadata, "$fingerprint\n${connection.getHeaderField("ETag").orEmpty()}")
        Files.newOutputStream(
            temporary,
            StandardOpenOption.CREATE,
            StandardOpenOption.WRITE,
            if (append) StandardOpenOption.APPEND else StandardOpenOption.TRUNCATE_EXISTING,
        ).use { output ->
            connection.inputStream.use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var downloaded = offset
                onProgress(downloaded, total)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue
                    output.write(buffer, 0, read)
                    downloaded += read
                    onProgress(downloaded, total)
                }
            }
        }
    } finally {
        connection.disconnect()
    }
    check(Files.size(temporary) > 0L) { "Download failed: nothing was sent" }
    check(expectedSize == null || Files.size(temporary) == expectedSize) { "Download ended before all audio was received" }
}
