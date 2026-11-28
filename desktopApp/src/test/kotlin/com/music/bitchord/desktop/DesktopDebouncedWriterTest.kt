package com.music.bitchord.desktop

import kotlinx.coroutines.*
import java.io.IOException
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class DesktopDebouncedWriterTest {
    @Test fun aBurstKeepsOnlyTheLatestValueAndCloseDoesNotWaitForTheDebounce() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val saved = Collections.synchronizedList(mutableListOf<Int>())
        val writer = DesktopDebouncedWriter<Int>(scope, settleMillis = 60_000) { saved += it }
        try {
            repeat(5_000) { assertTrue(writer.submit(it)) }
            assertTrue(saved.isEmpty())
            withTimeout(5_000) { writer.closeAndFlush() }
            assertEquals(listOf(4_999), saved.toList())
            assertFalse(writer.submit(5_000))
        } finally { scope.cancel() }
    }

    @Test fun submitDoesNotWaitForSlowStorageAndAnOlderWriteCannotOvertakeANewerOne() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val saved = Collections.synchronizedList(mutableListOf<Int>())
        val writer = DesktopDebouncedWriter<Int>(scope, settleMillis = 60_000) {
            if (it == 1) { entered.complete(Unit); release.await() }
            saved += it
        }
        try {
            writer.submit(1)
            val barrier = async { writer.flush() }
            withTimeout(5_000) { entered.await() }
            // This completes while storage is deliberately blocked, without releasing its mutex.
            repeat(1_000) { assertTrue(writer.submit(it + 2)) }
            assertTrue(saved.isEmpty())
            release.complete(Unit)
            withTimeout(5_000) { barrier.await(); writer.closeAndFlush() }
            assertEquals(listOf(1, 1_001), saved.toList())
        } finally { release.complete(Unit); scope.cancel() }
    }

    @Test fun explicitFlushMakesTheLatestValueAvailableForBackupWithoutClosingTheWriter() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val saved = mutableListOf<Int>()
        val caller = Thread.currentThread()
        var storageThread: Thread? = null
        val writer = DesktopDebouncedWriter<Int>(scope, settleMillis = 60_000) { storageThread = Thread.currentThread(); saved += it }
        try {
            writer.submit(42)
            writer.flush()
            assertEquals(listOf(42), saved)
            assertNotEquals(caller, storageThread)
            writer.flush()
            assertEquals(listOf(42), saved)
            writer.submit(43)
            withTimeout(5_000) { writer.closeAndFlush() }
            assertEquals(listOf(42, 43), saved)
        } finally { scope.cancel() }
    }

    @Test fun failedBackgroundWriteIsReportedAndDoesNotKillLaterUpdates() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val failed = CompletableDeferred<Exception>()
        val saved = CompletableDeferred<Int>()
        val attempts = AtomicInteger()
        val writer = DesktopDebouncedWriter<Int>(scope, settleMillis = 1, onFailure = { failed.complete(it) }) {
            if (attempts.incrementAndGet() == 1) throw IOException("Injected failure")
            saved.complete(it)
        }
        try {
            writer.submit(1)
            assertIs<IOException>(withTimeout(5_000) { failed.await() })
            writer.submit(2)
            assertEquals(2, withTimeout(5_000) { saved.await() })
            withTimeout(5_000) { writer.closeAndFlush() }
        } finally { scope.cancel() }
    }

    @Test fun closeReportsFailureInsteadOfClaimingTheLastValueWasSaved() = runBlocking<Unit> {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val writer = DesktopDebouncedWriter<Int>(scope, settleMillis = 60_000) { throw IOException("Storage is full") }
        try {
            writer.submit(1)
            assertFailsWith<IOException> { withTimeout(5_000) { writer.closeAndFlush() } }
        } finally { scope.cancel() }
    }
}
