package com.music.bitchord.data.stats

import java.io.File
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class RestoreJournalTest {
    private class ProcessDeath : Error()

    private fun inDirectory(test: (File) -> Unit) {
        val directory = Files.createTempDirectory("bitchord-restore-test").toFile()
        try { test(directory) } finally { directory.deleteRecursively() }
    }

    @Test fun restartAtEachPublicationBoundaryRestoresBothStores() = inDirectory { directory ->
        for (boundary in 0..2) {
            val file = File(directory, "undo")
            var statistics = "old"
            var settings = "old"
            val journal = RestoreJournal(file) { }
            assertThrows(ProcessDeath::class.java) {
                journal.restore("old".toByteArray(), publish = {
                    if (boundary == 0) throw ProcessDeath()
                    statistics = "new"
                    if (boundary == 1) throw ProcessDeath()
                    settings = "new"
                    throw ProcessDeath()
                }, rollback = { fail("A terminated process cannot run rollback") })
            }
            assertTrue(file.exists())
            RestoreJournal(file) { }.recover { bytes ->
                statistics = bytes.decodeToString()
                settings = bytes.decodeToString()
            }
            assertEquals("old", statistics)
            assertEquals("old", settings)
            assertFalse(file.exists())
        }
    }

    @Test fun aCommittedRestoreIsNotUndoneOnRestart() = inDirectory { directory ->
        val file = File(directory, "undo")
        var value = "old"
        RestoreJournal(file) { }.restore("old".toByteArray(), { value = "new" }, { fail() })
        RestoreJournal(file) { }.recover { value = "unexpected" }
        assertEquals("new", value)
        assertFalse(file.exists())
    }

    @Test fun ordinaryFailureRollsBackBeforeReturning() = inDirectory { directory ->
        val file = File(directory, "undo")
        var value = "old"
        assertThrows(IllegalStateException::class.java) {
            RestoreJournal(file) { }.restore("old".toByteArray(), {
                value = "partial"
                error("settings write failed")
            }, { value = it.decodeToString() })
        }
        assertEquals("old", value)
        assertFalse(file.exists())
    }

    @Test fun failedRollbackRetainsUndoAndRejectsAnotherRestore() = inDirectory { directory ->
        val file = File(directory, "undo")
        val journal = RestoreJournal(file) { }
        val failure = assertThrows(IllegalStateException::class.java) {
            journal.restore("old".toByteArray(), { error("publish failed") }, { error("disk full") })
        }
        assertEquals("disk full", failure.suppressed.single().message)
        assertEquals("old", file.readText())
        assertThrows(IllegalStateException::class.java) {
            journal.restore("wrong".toByteArray(), { fail() }, { fail() })
        }
        var recovered = ""
        journal.recover { recovered = it.decodeToString() }
        assertEquals("old", recovered)
        assertFalse(file.exists())
    }

    @Test fun recoveryCanItselfBeInterruptedAndRetried() = inDirectory { directory ->
        val file = File(directory, "undo")
        val journal = RestoreJournal(file) { }
        assertThrows(ProcessDeath::class.java) {
            journal.restore("old".toByteArray(), { throw ProcessDeath() }, { fail() })
        }
        assertThrows(ProcessDeath::class.java) {
            journal.recover { throw ProcessDeath() }
        }
        assertTrue(file.exists())
        journal.recover { assertEquals("old", it.decodeToString()) }
        assertFalse(file.exists())
    }

    @Test fun unpublishedTemporaryRecordIsNeverRecovered() = inDirectory { directory ->
        File(directory, "undo.tmp").writeText("truncated")
        RestoreJournal(File(directory, "undo")) { }.recover { fail() }
        var published = false
        RestoreJournal(File(directory, "undo")) { }.restore("valid".toByteArray(), { published = true }, { fail() })
        assertTrue(published)
    }

    @Test fun directorySyncFailureBeforePublicationDoesNotMutateStores() = inDirectory { directory ->
        val file = File(directory, "undo")
        assertThrows(IllegalStateException::class.java) {
            RestoreJournal(file) { error("sync failed") }.restore("old".toByteArray(), { fail() }, { fail() })
        }
        assertEquals("old", file.readText())
        RestoreJournal(file) { }.recover { assertEquals("old", it.decodeToString()) }
    }

    @Test fun undoIsSyncedBeforePublishAndRetiredAfterwards() = inDirectory { directory ->
        val file = File(directory, "undo")
        val events = mutableListOf<String>()
        RestoreJournal(file) { events += if (file.exists()) "undo durable" else "undo retired" }
            .restore("old".toByteArray(), { events += "publish" }, { fail() })
        assertEquals(listOf("undo durable", "publish", "undo retired"), events)
    }

    @Test fun retirementSyncFailureDoesNotStartAnUnjournaledRollback() = inDirectory { directory ->
        val file = File(directory, "undo")
        var syncs = 0
        var value = "old"
        assertThrows(IllegalStateException::class.java) {
            RestoreJournal(file) { if (++syncs == 2) error("retirement sync failed") }
                .restore("old".toByteArray(), { value = "new" }, { fail("No undo record remains") })
        }
        assertEquals("new", value)
        assertFalse(file.exists())
    }
}
