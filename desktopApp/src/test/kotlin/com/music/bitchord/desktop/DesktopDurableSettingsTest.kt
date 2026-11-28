package com.music.bitchord.desktop

import java.nio.file.Files
import java.util.prefs.AbstractPreferences
import java.util.prefs.BackingStoreException
import kotlin.test.*

/** In-memory backing store with restart from durable state; never touches the user's settings. */
internal class DurablePreferences : AbstractPreferences(null, "") {
    val memory = mutableMapOf<String, String>()
    val disk = mutableMapOf<String, String>()
    var writes = 0
    var flushes = 0
    var failWrite = Int.MAX_VALUE
    var failFlush = Int.MAX_VALUE
    var crashFlush = Int.MAX_VALUE
    override fun putSpi(key: String, value: String) {
        if (++writes == failWrite) throw IllegalStateException("Injected interrupted write")
        memory[key] = value
    }
    override fun getSpi(key: String) = memory[key]
    override fun removeSpi(key: String) { memory.remove(key) }
    override fun keysSpi() = memory.keys.toTypedArray()
    override fun childrenNamesSpi() = emptyArray<String>()
    override fun childSpi(name: String): AbstractPreferences = error("No children")
    override fun removeNodeSpi() { memory.clear() }
    override fun syncSpi() = Unit
    override fun flushSpi() {
        flushes++
        if (flushes == crashFlush) throw SimulatedCrash()
        if (flushes == failFlush) throw BackingStoreException("Injected flush failure")
        disk.clear(); disk.putAll(memory)
    }
    fun restart() { memory.clear(); memory.putAll(disk); failWrite = Int.MAX_VALUE; failFlush = Int.MAX_VALUE; crashFlush = Int.MAX_VALUE }
}
private class SimulatedCrash : Error()

class DesktopDurableSettingsTest {
    @Test fun onlyOneInstanceCanOwnSettingsAndExitReleasesTheLock() {
        val directory = Files.createTempDirectory("bitchord-instance-test-")
        val path = directory.resolve("instance.lock")
        try {
            DesktopInstanceLock.acquire(path)!!.use {
                assertNull(DesktopInstanceLock.acquire(path))
            }
            DesktopInstanceLock.acquire(path)!!.use { }
        } finally { Files.deleteIfExists(path); Files.deleteIfExists(directory) }
    }

    @Test fun interruptedChunkReplacementNeverMixesGenerations() {
        for (point in 1..7) {
            val p = DurablePreferences()
            val old = "a".repeat(9000)
            DesktopPreferenceChunks.write(p, "playlist", old)
            p.failWrite = p.writes + point
            runCatching { DesktopPreferenceChunks.write(p, "playlist", "b".repeat(13000)) }
            p.restart()
            assertTrue(DesktopPreferenceChunks.read(p, "playlist") in listOf(old, "b".repeat(13000)), "write boundary $point")
        }
    }

    @Test fun flushFailuresPropagateAndPreserveWholeValue() {
        for (point in 1..3) {
            val p = DurablePreferences()
            DesktopPreferenceChunks.write(p, "key", "old")
            p.failFlush = p.flushes + point
            assertFailsWith<BackingStoreException> { DesktopPreferenceChunks.write(p, "key", "new".repeat(4000)) }
            p.restart()
            assertTrue(DesktopPreferenceChunks.read(p, "key") in listOf("old", "new".repeat(4000)))
        }
    }

    @Test fun corruptActiveGenerationFallsBackAndCanBeReplaced() {
        val p = DurablePreferences()
        DesktopPreferenceChunks.write(p, "key", "old")
        DesktopPreferenceChunks.write(p, "key", "new")
        val manifest = p.memory.values.single { it.startsWith("2|") }
        val slot = manifest.split('|')[2].substringBefore(':')
        p.memory.keys.filter { it.startsWith("bc.v2.d.") && it.endsWith(".$slot.0") }.forEach { p.memory[it] = "corrupt" }
        assertEquals("old", DesktopPreferenceChunks.read(p, "key"))
        DesktopPreferenceChunks.write(p, "key", "recovered")
        assertEquals("recovered", DesktopPreferenceChunks.read(p, "key"))
    }

    @Test fun legacyChunksMigrateAndDeleteNeverResurrectsThem() {
        val p = DurablePreferences()
        p.put("legacy.0", "old"); p.put("legacy.1", "value"); p.flush()
        DesktopPreferenceChunks.write(p, "legacy", "new")
        assertEquals(mapOf("legacy" to "new"), DesktopPreferenceChunks.snapshot(p))
        DesktopPreferenceChunks.remove(p, "legacy")
        p.put("legacy.0", "stale")
        assertNull(DesktopPreferenceChunks.read(p, "legacy"))
        assertTrue(DesktopPreferenceChunks.snapshot(p).isEmpty())
    }

    @Test fun repeatedWritesKeepStorageBoundedAndAcceptMaximumKeyLength() {
        val p = DurablePreferences()
        val key = "k".repeat(80)
        repeat(30) { DesktopPreferenceChunks.write(p, key, "value-$it") }
        assertEquals("value-29", DesktopPreferenceChunks.read(p, key))
        assertTrue(p.keys().size <= 4)
    }

    @Test fun backupRoundTripIsUniqueFilteredAndRestoresOnlyPortableData() {
        val p = DurablePreferences()
        DesktopPreferenceChunks.write(p, "playlists", "x".repeat(12000))
        DesktopPreferenceChunks.write(p, "spotify_cookie", "private")
        DesktopPreferenceChunks.write(p, "downloads", "local-path")
        val directory = Files.createTempDirectory("bitchord-backup-test-").toFile()
        try {
            val first = DesktopBackupStorage.export(p, directory)
            val second = DesktopBackupStorage.export(p, directory)
            assertNotEquals(first.name, second.name)
            val data = DesktopBackupStorage.read(first)
            assertEquals(mapOf("playlists" to "x".repeat(12000)), data)
            assertFalse(first.readText().contains("private"))
            DesktopBackupStorage.schedule(p, mapOf("theme" to "dark", "spotify_cookie" to "injected"))
            assertEquals("x".repeat(12000), DesktopPreferenceChunks.read(p, "playlists"))
            DesktopBackupStorage.recover(p)
            assertNull(DesktopPreferenceChunks.read(p, "playlists"))
            assertEquals("dark", DesktopPreferenceChunks.read(p, "theme"))
            assertEquals("private", DesktopPreferenceChunks.read(p, "spotify_cookie"))
            assertEquals("local-path", DesktopPreferenceChunks.read(p, "downloads"))
        } finally { directory.listFiles()?.forEach { it.delete() }; directory.delete() }
    }

    @Test fun restoreSurvivesRestartAtEveryDurableBoundary() {
        for (point in 1..25) {
            val p = DurablePreferences()
            DesktopPreferenceChunks.write(p, "theme", "old")
            DesktopPreferenceChunks.write(p, "history", "before")
            DesktopBackupStorage.schedule(p, mapOf("theme" to "new", "playlists" to "after"))
            p.crashFlush = p.flushes + point
            try { DesktopBackupStorage.recover(p) } catch (_: SimulatedCrash) { }
            p.restart()
            DesktopBackupStorage.recover(p)
            assertEquals("new", DesktopPreferenceChunks.read(p, "theme"), "boundary $point")
            assertEquals("after", DesktopPreferenceChunks.read(p, "playlists"))
            assertNull(DesktopPreferenceChunks.read(p, "history"))
        }
    }

    @Test fun malformedBackupAndLegacyChunkHolesAreRejected() {
        assertFails { DesktopBackupStorage.parse("""{"app":"Other","format":2,"settings":{}}""") }
        assertFails { DesktopBackupStorage.parse("""{"app":"BitChord","format":2,"settings":{"theme":true}}""") }
        assertFails { DesktopBackupStorage.parse("""{"app":"BitChord","format":1,"settings":{"k.0":"a","k.2":"b"}}""") }
        assertEquals(mapOf("k" to "ab"), DesktopBackupStorage.parse("""{"app":"BitChord","format":1,"settings":{"k.0":"a","k.1":"b"}}"""))
    }

    @Test fun concurrentWritersPublishCompleteValues() {
        val p = DurablePreferences()
        val failures = java.util.concurrent.ConcurrentLinkedQueue<Throwable>()
        val writers = (1..3).map { writer -> Thread {
            try {
                repeat(12) { DesktopPreferenceChunks.write(p, "key", writer.toString().repeat(5000)) }
            } catch (failure: Throwable) { failures.add(failure) }
        }.apply { start() } }
        writers.forEach { it.join() }
        assertTrue(failures.isEmpty(), failures.toString())
        assertTrue(DesktopPreferenceChunks.read(p, "key") in (1..3).map { it.toString().repeat(5000) })
    }

    @Test fun failedRestoreRollsBackBeforeReturningFailure() {
        val p = DurablePreferences()
        DesktopPreferenceChunks.write(p, "theme", "old")
        DesktopBackupStorage.schedule(p, mapOf("theme" to "new", "history" to "restored"))
        p.failFlush = p.flushes + 5
        assertFailsWith<BackingStoreException> { DesktopBackupStorage.recover(p) }
        assertEquals("old", DesktopPreferenceChunks.read(p, "theme"))
        assertNull(DesktopPreferenceChunks.read(p, "history"))
        p.restart()
        DesktopBackupStorage.recover(p)
        assertEquals("new", DesktopPreferenceChunks.read(p, "theme"))
    }

    @Test fun cancelCanClearAMalformedPendingBackupWithoutChangingSettings() {
        val p = DurablePreferences()
        DesktopPreferenceChunks.write(p, "theme", "old")
        DesktopPreferenceChunks.write(p, "restore_pending_v1", "not valid JSON")
        assertFails { DesktopBackupStorage.recover(p) }
        DesktopBackupStorage.cancelPendingRestore(p)
        DesktopBackupStorage.recover(p)
        assertEquals("old", DesktopPreferenceChunks.read(p, "theme"))
        assertNull(DesktopPreferenceChunks.read(p, "restore_pending_v1"))
    }

    @Test fun cancelRollsBackAnInterruptedRestoreBeforeRemovingItsJournal() {
        val p = DurablePreferences()
        DesktopPreferenceChunks.write(p, "theme", "old")
        DesktopPreferenceChunks.write(p, "history", "before")
        DesktopBackupStorage.schedule(p, mapOf("theme" to "new", "playlists" to "after"))
        p.crashFlush = p.flushes + 7
        assertFailsWith<SimulatedCrash> { DesktopBackupStorage.recover(p) }
        p.restart()
        assertNotNull(DesktopPreferenceChunks.read(p, "restore_undo_v1"))
        DesktopBackupStorage.cancelPendingRestore(p)
        p.restart()
        DesktopBackupStorage.recover(p)
        assertEquals("old", DesktopPreferenceChunks.read(p, "theme"))
        assertEquals("before", DesktopPreferenceChunks.read(p, "history"))
        assertNull(DesktopPreferenceChunks.read(p, "playlists"))
        assertNull(DesktopPreferenceChunks.read(p, "restore_undo_v1"))
    }

    @Test fun replacementRestoreKeepsUndoUntilNewRequestIsApplied() {
        val p = DurablePreferences()
        DesktopPreferenceChunks.write(p, "theme", "original")
        DesktopPreferenceChunks.write(p, "history", "before")
        DesktopBackupStorage.schedule(p, mapOf("theme" to "failed backup", "playlists" to "partial"))
        p.crashFlush = p.flushes + 7
        assertFailsWith<SimulatedCrash> { DesktopBackupStorage.recover(p) }
        p.restart()

        assertNotNull(DesktopPreferenceChunks.read(p, "restore_undo_v1"))
        DesktopBackupStorage.schedule(p, mapOf("theme" to "replacement"))
        assertNotNull(DesktopPreferenceChunks.read(p, "restore_undo_v1"))
        p.restart()
        DesktopBackupStorage.recover(p)

        assertEquals("replacement", DesktopPreferenceChunks.read(p, "theme"))
        assertNull(DesktopPreferenceChunks.read(p, "history"))
        assertNull(DesktopPreferenceChunks.read(p, "playlists"))
        assertNull(DesktopPreferenceChunks.read(p, "restore_undo_v1"))
        assertNull(DesktopPreferenceChunks.read(p, "restore_pending_v1"))
    }

    @Test fun failedCancelRetainsUndoDataForTheNextAttempt() {
        val p = DurablePreferences()
        DesktopPreferenceChunks.write(p, "theme", "old")
        DesktopBackupStorage.schedule(p, mapOf("theme" to "new"))
        p.crashFlush = p.flushes + 5
        assertFailsWith<SimulatedCrash> { DesktopBackupStorage.recover(p) }
        p.restart()
        p.failFlush = p.flushes + 1
        assertFailsWith<BackingStoreException> { DesktopBackupStorage.cancelPendingRestore(p) }
        assertNotNull(DesktopPreferenceChunks.read(p, "restore_undo_v1"))
        p.restart()
        DesktopBackupStorage.cancelPendingRestore(p)
        DesktopBackupStorage.recover(p)
        assertEquals("old", DesktopPreferenceChunks.read(p, "theme"))
    }
}
