package com.music.bitchord.download

import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflinePackageTest {
    @Test fun identitySuffixStillLeavesRoomForUnicodeTitles() {
        val stem = downloadDisplayStem("歌🎵".repeat(100))
        assertTrue(stem.toByteArray(Charsets.UTF_8).size <= 160)
        assertTrue((stem + " [${downloadStorageKey("track")}].flac.part.meta").toByteArray(Charsets.UTF_8).size < 255)
        assertTrue(!Character.isHighSurrogate(stem.last()))
    }

    @Test fun collidingJvmIdsAndRetriesCannotDeleteEarlierPackages() {
        val parent = Files.createTempDirectory("offline-packages").toFile()
        try {
            assertEquals("Aa".hashCode(), "BB".hashCode())
            val first = newOfflinePackage(parent, "Aa")
            val playlist = first.resolve("playlist.m3u8").apply { writeText("first") }
            val collision = newOfflinePackage(parent, "BB")
            val retry = newOfflinePackage(parent, "Aa")
            assertNotEquals(first, collision)
            assertNotEquals(first, retry)
            retry.deleteRecursively()
            assertTrue(playlist.isFile)
            assertEquals("first", playlist.readText())
        } finally { parent.deleteRecursively() }
    }
}
