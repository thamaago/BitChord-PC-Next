package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class DesktopDownloadSchedulerTest {
    private fun song(id: String) = Song(id, "Track", "Artist", null)

    @Test fun preparationSkipsExistingFilesAndRetryKeepsRepairedMetadata(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val library = DesktopDownloadLibrary(listOf(song("missing").copy(localPath = "/gone"), song("existing"))) { }
        val attempts = Channel<Song>(Channel.UNLIMITED)
        var fail = true
        val scheduler = DesktopDownloadScheduler(scope, prepare = {
            library.prepareDownload(it) { saved -> saved.videoId == "existing" }
        }) { track, _ ->
            attempts.send(track)
            if (fail) Result.failure(IllegalStateException("offline")) else Result.success(track)
        }
        try {
            scheduler.enqueue(song("existing"))
            withTimeout(5_000) { scheduler.active.first { it.isEmpty() } }
            scheduler.enqueue(song("missing").copy(localPath = "/gone"))
            assertEquals(null, withTimeout(5_000) { attempts.receive() }.localPath)
            val failed = withTimeout(5_000) { scheduler.active.first { it["missing"]?.state is DesktopDownloadState.Failed } }
            assertEquals(null, failed.getValue("missing").song.localPath)
            // Wait for the failed attempt to release ownership before retrying.
            scope.coroutineContext[kotlinx.coroutines.Job]!!.children.toList().forEach { it.join() }
            fail = false
            scheduler.retry("missing")
            assertEquals(null, withTimeout(5_000) { attempts.receive() }.localPath)
            withTimeout(5_000) { scheduler.active.first { it.isEmpty() } }
        } finally { scope.cancel() }
    }

    @Test fun cancellationDuringFileCheckCannotStartATransfer(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val transfers = java.util.concurrent.atomic.AtomicInteger()
        val scheduler = DesktopDownloadScheduler(scope, prepare = {
            entered.countDown()
            check(release.await(5, TimeUnit.SECONDS))
            it
        }) { track, _ -> transfers.incrementAndGet(); Result.success(track) }
        try {
            scheduler.enqueue(song("a"))
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            scheduler.cancelAll()
            assertTrue(scheduler.active.value.isEmpty())
            release.countDown()
            scope.coroutineContext[kotlinx.coroutines.Job]!!.children.toList().forEach { it.join() }
            assertEquals(0, transfers.get())
        } finally { release.countDown(); scope.cancel() }
    }

    @Test fun slowPersistenceDoesNotBlockQueueActions(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val actions = Executors.newSingleThreadExecutor()
        val scheduler = DesktopDownloadScheduler(scope, onSaved = {
            if (it.videoId == "a") {
                entered.countDown()
                check(release.await(5, TimeUnit.SECONDS))
            }
        }) { track, _ -> Result.success(track) }
        try {
            scheduler.enqueue(song("a"))
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            actions.submit {
                scheduler.cancel("a")
                scheduler.enqueue(song("b"))
            }.get(2, TimeUnit.SECONDS)
            assertTrue(scheduler.active.value.containsKey("a"))
            release.countDown()
            withTimeout(5_000) { scheduler.active.first { it.isEmpty() } }
        } finally {
            release.countDown()
            actions.shutdownNow()
            scope.cancel()
        }
    }

    @Test fun completionIsPersistedWithoutAnyFinishedEventSubscriber(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        var persisted = emptyList<Song>()
        val library = DesktopDownloadLibrary(emptyList()) { persisted = it }
        val scheduler = DesktopDownloadScheduler(scope, onSaved = library::record) { track, _ -> Result.success(track) }
        try {
            scheduler.enqueueAll((0..249).map { song("$it") })
            withTimeout(5_000) { library.songs.first { it.size == 250 } }
            withTimeout(5_000) { scheduler.active.first { it.isEmpty() } }
            assertEquals(250, persisted.size)
        } finally { scope.cancel() }
    }

    @Test fun aFailedInventoryWriteIsShownAsRetryableFailure(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val scheduler = DesktopDownloadScheduler(scope, onSaved = { error("disk failed") }) { track, _ -> Result.success(track) }
        try {
            scheduler.enqueue(song("a"))
            val active = withTimeout(5_000) { scheduler.active.first { it["a"]?.state is DesktopDownloadState.Failed } }
            assertEquals("disk failed", (active.getValue("a").state as DesktopDownloadState.Failed).reason)
        } finally { scope.cancel() }
    }

    @Test fun cancellingOneTransferStillDrainsWaitingTracks(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val started = Channel<String>(Channel.UNLIMITED)
        val release = CompletableDeferred<Unit>()
        val scheduler = DesktopDownloadScheduler(scope) { track, _ ->
            started.send(track.videoId)
            release.await()
            Result.success(track)
        }
        try {
            scheduler.enqueueAll((1..5).map { song("$it") })
            withTimeout(5_000) { repeat(4) { started.receive() } }
            scheduler.cancel("1")
            assertEquals("5", withTimeout(5_000) { started.receive() })
            release.complete(Unit)
            withTimeout(5_000) { scheduler.active.first { it.isEmpty() } }
        } finally { scope.cancel() }
    }

    @Test fun enqueueAfterIdleDoesNotNeedAnotherEnqueueToWakeWorkers(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val completed = Channel<String>(Channel.UNLIMITED)
        val scheduler = DesktopDownloadScheduler(scope) { track, _ ->
            completed.send(track.videoId)
            Result.success(track)
        }
        try {
            repeat(100) { index ->
                scheduler.enqueue(song("$index"))
                assertEquals("$index", withTimeout(5_000) { completed.receive() })
                withTimeout(5_000) { scheduler.active.first { it.isEmpty() } }
            }
        } finally { scope.cancel() }
    }

    @Test fun cancellationDoesNotLeaveRunningRowsBehind(): Unit = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val started = CompletableDeferred<Unit>()
        val scheduler = DesktopDownloadScheduler(scope) { _, _ ->
            started.complete(Unit)
            awaitCancellation()
        }
        try {
            scheduler.enqueue(song("cancelled"))
            withTimeout(5_000) { started.await() }
            scheduler.cancel("cancelled")
            assertFalse(scheduler.active.value.containsKey("cancelled"))
        } finally { scope.cancel() }
    }
}
