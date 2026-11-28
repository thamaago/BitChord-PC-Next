package com.music.bitchord.desktop

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlin.test.*

class DesktopBackupActionsTest {
    private class Operations : DesktopBackupOperations {
        var export: suspend () -> File = { error("Unexpected export") }
        var choose: suspend () -> DesktopBackupPreview? = { error("Unexpected chooser") }
        var schedule: suspend (Map<String, String>) -> Unit = { error("Unexpected schedule") }
        override suspend fun export() = export.invoke()
        override suspend fun choose() = choose.invoke()
        override suspend fun schedule(settings: Map<String, String>) = schedule.invoke(settings)
    }
    private suspend fun DesktopBackupActions.idle() = withTimeout(5_000) { state.first { !it.busy } }

    @Test fun choosingAndDismissingPreviewDoesNotWriteAnySettings() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val operations = Operations().apply { choose = { DesktopBackupPreview("fixture.json", mapOf("theme" to "dark")) } }
        val actions = DesktopBackupActions(scope, operations) { error("Unexpected close") }
        try {
            actions.choose()
            assertEquals("fixture.json", actions.idle().preview?.name)
            actions.dismissPreview()
            assertNull(actions.state.value.preview)
            actions.confirm() // A dismissed preview cannot schedule a restore.
            assertFalse(actions.state.value.busy)
        } finally { scope.cancel() }
    }

    @Test fun schedulingFailureKeepsPreviewAndOnlySuccessfulRetryClosesTheApp() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val calls = AtomicInteger()
        val closes = AtomicInteger()
        val operations = Operations().apply {
            choose = { DesktopBackupPreview("fixture.json", mapOf("theme" to "dark")) }
            schedule = { if (calls.incrementAndGet() == 1) throw IOException("Storage is full") }
        }
        val actions = DesktopBackupActions(scope, operations) { closes.incrementAndGet() }
        try {
            actions.choose(); actions.idle(); actions.confirm()
            val failed = actions.idle()
            assertEquals("Storage is full", failed.error)
            assertNotNull(failed.preview)
            assertEquals(0, closes.get())
            actions.dismissMessage(); actions.confirm(); actions.idle()
            assertEquals(1, closes.get()); assertNull(actions.state.value.preview)
        } finally { scope.cancel() }
    }

    @Test fun duplicateConfirmationAndDismissalCannotRaceAnActiveRestore() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val calls = AtomicInteger()
        val closes = AtomicInteger()
        val operations = Operations().apply {
            choose = { DesktopBackupPreview("fixture.json", mapOf("theme" to "dark")) }
            schedule = { calls.incrementAndGet(); entered.complete(Unit); release.await() }
        }
        val actions = DesktopBackupActions(scope, operations) { closes.incrementAndGet() }
        try {
            actions.choose(); actions.idle(); actions.confirm()
            withTimeout(5_000) { entered.await() }
            actions.confirm(); actions.dismissPreview(); actions.choose(); actions.export()
            assertEquals(1, calls.get()); assertNotNull(actions.state.value.preview)
            release.complete(Unit); actions.idle()
            assertEquals(1, closes.get())
        } finally { release.complete(Unit); scope.cancel() }
    }

    @Test fun cancelingTheChooserLeavesNoPendingConfirmation() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val operations = Operations().apply { choose = { null } }
        val actions = DesktopBackupActions(scope, operations) { error("Unexpected close") }
        try {
            actions.choose()
            val state = actions.idle()
            assertNull(state.preview); assertNull(state.error)
        } finally { scope.cancel() }
    }

    @Test fun exportFailureCanBeDismissedAndRetried() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val operations = Operations().apply { export = { throw IOException("Permission denied") } }
        val actions = DesktopBackupActions(scope, operations) { error("Unexpected close") }
        try {
            actions.export(); assertEquals("Permission denied", actions.idle().error)
            actions.dismissMessage(); assertNull(actions.state.value.error)
            operations.export = { File("fixture-export.json") }
            actions.export(); assertEquals("fixture-export.json", actions.idle().exported?.name)
            assertNull(actions.state.value.error)
        } finally { scope.cancel() }
    }

    @Test fun validatedPreviewConfirmationAndStartupRecoveryWorkTogetherOnIsolatedData() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val preferences = DurablePreferences()
        DesktopPreferenceChunks.write(preferences, "theme", "before")
        DesktopPreferenceChunks.write(preferences, "spotify_cookie", "keep-private")
        val fixture = Files.createTempFile("bitchord-restore-flow-", ".json").toFile()
        fixture.writeText("""{"app":"BitChord","format":2,"settings":{"theme":"after","spotify_cookie":"must-not-import"}}""")
        val operations = Operations().apply {
            choose = { DesktopBackupPreview(fixture.name, DesktopBackupStorage.read(fixture)) }
            schedule = { DesktopBackupStorage.schedule(preferences, it) }
        }
        val closed = CompletableDeferred<Unit>()
        val actions = DesktopBackupActions(scope, operations) { closed.complete(Unit) }
        try {
            actions.choose()
            assertEquals(mapOf("theme" to "after"), actions.idle().preview?.settings)
            assertEquals("before", DesktopPreferenceChunks.read(preferences, "theme"))
            actions.confirm(); withTimeout(5_000) { closed.await() }; actions.idle()
            assertEquals("before", DesktopPreferenceChunks.read(preferences, "theme"))
            DesktopBackupStorage.recover(preferences)
            assertEquals("after", DesktopPreferenceChunks.read(preferences, "theme"))
            assertEquals("keep-private", DesktopPreferenceChunks.read(preferences, "spotify_cookie"))
        } finally { scope.cancel(); fixture.delete() }
    }
}
