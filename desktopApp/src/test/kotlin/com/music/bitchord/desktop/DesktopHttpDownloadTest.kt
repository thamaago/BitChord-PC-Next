package com.music.bitchord.desktop

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class DesktopHttpDownloadTest {
    private fun completedPart(etag: String, advertisedSize: Int, expectRestart: Boolean) = runBlocking {
        val bytes = ByteArray(16384) { (it % 251).toByte() }
        val requests = java.util.Collections.synchronizedList(mutableListOf<String?>())
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/audio") { exchange ->
            val range = exchange.requestHeaders.getFirst("Range")
            requests += range
            exchange.responseHeaders.set("ETag", if (range == null) "\"original\"" else etag)
            if (range != null) {
                exchange.responseHeaders.set("Content-Range", "bytes */$advertisedSize")
                exchange.sendResponseHeaders(416, -1)
                exchange.close()
            } else {
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
        }
        server.start()
        val directory = Files.createTempDirectory("completed-audio")
        try {
            val part = directory.resolve("audio.part")
            val meta = directory.resolve("audio.meta")
            val url = "http://127.0.0.1:${server.address.port}/audio"
            try {
                downloadHttpAudio(url, emptyMap(), "HIGH", "aac", part, meta, "test") { done, total ->
                    if (done == total) throw CancellationException("stop at EOF before publication")
                }
                fail("must stop before publication")
            } catch (_: CancellationException) { }
            assertArrayEquals(bytes, Files.readAllBytes(part))
            downloadHttpAudio(url, emptyMap(), "HIGH", "aac", part, meta, "test") { _, _ -> }
            org.junit.Assert.assertEquals("bytes=${bytes.size}-", requests[1])
            org.junit.Assert.assertEquals(if (expectRestart) 3 else 2, requests.size)
            if (expectRestart) assertNull(requests.last())
            assertArrayEquals(bytes, Files.readAllBytes(part))
        } finally {
            server.stop(0)
            directory.toFile().deleteRecursively()
        }
    }

    @Test fun completePartIsAcceptedOnlyWithMatchingSizeAndValidator() = completedPart("\"original\"", 16384, false)
    @Test fun range416WithChangedValidatorRestartsCleanly() = completedPart("\"new\"", 16384, true)
    @Test fun range416WithDifferentLengthRestartsCleanly() = completedPart("\"original\"", 16385, true)

    private fun exercise(test: suspend (String, java.nio.file.Path, java.nio.file.Path, AtomicReference<String?>) -> Unit) = runBlocking {
        val bytes = ByteArray(65_536) { (it % 251).toByte() }
        val range = AtomicReference<String?>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/audio") { exchange ->
            val requested = exchange.requestHeaders.getFirst("Range")
            range.set(requested)
            val start = requested?.substringAfter("bytes=")?.substringBefore('-')?.toInt() ?: 0
            exchange.responseHeaders.set("ETag", "\"audio-v1\"")
            if (requested != null) exchange.responseHeaders.set("Content-Range", "bytes $start-${bytes.lastIndex}/${bytes.size}")
            exchange.sendResponseHeaders(if (requested == null) 200 else 206, (bytes.size - start).toLong())
            exchange.responseBody.use { it.write(bytes, start, bytes.size - start) }
        }
        server.start()
        val directory = Files.createTempDirectory("http-audio")
        try {
            val temporary = directory.resolve("audio.part")
            val metadata = directory.resolve("audio.part.meta")
            val url = "http://127.0.0.1:${server.address.port}/audio"
            try {
                downloadHttpAudio(url, emptyMap(), "HIGH", "aac", temporary, metadata, "test") { done, _ ->
                    if (done > 0) throw CancellationException("interrupt first transfer")
                }
                fail("first transfer must be interrupted")
            } catch (_: CancellationException) { }
            assertTrue(Files.size(temporary) in 1 until bytes.size.toLong())
            test(url, temporary, metadata, range)
            assertArrayEquals(bytes, Files.readAllBytes(temporary))
        } finally {
            server.stop(0)
            directory.toFile().deleteRecursively()
        }
    }

    @Test fun matchingRepresentationResumesWithRange(): Unit = exercise { url, temporary, metadata, range ->
        downloadHttpAudio(url, emptyMap(), "HIGH", "aac", temporary, metadata, "test") { _, _ -> }
        assertNotNull(range.get())
    }

    @Test fun changingQualityRestartsInsteadOfMixingBytes(): Unit = exercise { url, temporary, metadata, range ->
        downloadHttpAudio(url, emptyMap(), "LOW", "aac", temporary, metadata, "test") { _, _ -> }
        assertNull(range.get())
    }

    @Test fun partialFilesWithoutValidatorsAreRestarted(): Unit = exercise { url, temporary, metadata, range ->
        Files.delete(metadata)
        downloadHttpAudio(url, emptyMap(), "HIGH", "aac", temporary, metadata, "test") { _, _ -> }
        assertNull(range.get())
    }
}
