package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

class DesktopDownloadLibraryTest {
    private fun song(id: String) = Song(id, "Title [Live]", "Artist", null, localPath = "Music/$id.flac")

    @Test fun externallyDeletedFileCanBeDownloadedAgainWithoutRestart() {
        val path = java.nio.file.Files.createTempFile("external-download", ".flac")
        val recorded = song("a").copy(localPath = path.toString(), localUri = path.toUri().toString())
        var persisted = listOf(recorded)
        val library = DesktopDownloadLibrary(persisted) { persisted = it }
        val exists: (Song) -> Boolean = { java.nio.file.Files.exists(java.nio.file.Path.of(it.localPath!!)) }
        try {
            assertNull(library.prepareDownload(recorded, exists))
            java.nio.file.Files.delete(path)
            val retry = library.prepareDownload(recorded, exists)!!
            assertEquals(recorded.videoId, retry.videoId)
            assertNull(retry.localPath)
            assertNull(retry.localUri)
            assertTrue(persisted.isEmpty())
        } finally { java.nio.file.Files.deleteIfExists(path) }
    }

    @Test fun staleRecordFailureDoesNotQueueOrDiscardAndUnrelatedLocalFilesAreSkipped() {
        val library = DesktopDownloadLibrary(listOf(song("a"))) { error("disk full") }
        assertThrows(IllegalStateException::class.java) { library.prepareDownload(song("a")) { false } }
        assertEquals(1, library.songs.value.size)
        assertNull(library.prepareDownload(song("local")) { false })
        assertNotNull(library.prepareDownload(song("remote").copy(localPath = null)) { false })
    }

    @Test fun inventorySurvivesMoreThanTwoHundredDownloadsWithoutUiSubscribers() {
        var persisted = emptyList<Song>()
        val library = DesktopDownloadLibrary(emptyList()) { persisted = it }
        repeat(250) { library.record(song("$it")) }
        val reloaded = DesktopDownloadLibrary(persisted) { }
        assertEquals(250, reloaded.songs.value.size)
        assertEquals((0..249).map { "$it" }.toSet(), persisted.map { it.videoId }.toSet())
    }

    @Test fun persistenceFailureDoesNotPublishSuccessAndCanBeRetried() {
        var fail = true
        val library = DesktopDownloadLibrary(emptyList()) { check(!fail) { "disk failed" } }
        assertThrows(IllegalStateException::class.java) { library.record(song("a")) }
        assertTrue(library.songs.value.isEmpty())
        fail = false
        library.record(song("a"))
        assertEquals("a", library.songs.value.single().videoId)
    }

    @Test fun concurrentCompletionAndRemovalDoNotLoseUnrelatedRecords() {
        var persisted = emptyList<Song>()
        val library = DesktopDownloadLibrary(listOf(song("remove"))) { persisted = it }
        val pool = Executors.newFixedThreadPool(4)
        try {
            val jobs = (0..99).map { id -> pool.submit { library.record(song("$id")) } }
            val removing = pool.submit { library.remove("remove") }
            jobs.forEach { it.get(5, TimeUnit.SECONDS) }
            removing.get(5, TimeUnit.SECONDS)
            assertEquals(100, persisted.size)
            assertFalse(persisted.any { it.videoId == "remove" })
        } finally { pool.shutdownNow() }
    }

    @Test fun localMetadataUsesRecordedTitlesInsteadOfTechnicalFilenames() {
        val path = java.nio.file.Paths.get("Music", "Artist - Title [" + "a".repeat(64) + "].flac")
        val recorded = song("a").copy(localPath = path.toString())
        val indexed = downloadedMetadataByPath(listOf(recorded))
        assertEquals("Title [Live]", indexed[path.toAbsolutePath().normalize().toString()]?.title)
    }
}
