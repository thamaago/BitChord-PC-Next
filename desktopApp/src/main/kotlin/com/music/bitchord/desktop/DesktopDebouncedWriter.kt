package com.music.bitchord.desktop

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** One latest value and one writer, regardless of how many slider updates arrive during disk IO. */
internal class DesktopDebouncedWriter<T>(
    scope: CoroutineScope,
    private val settleMillis: Long = 350,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val onFailure: (Exception) -> Unit = {},
    private val persist: suspend (T) -> Unit,
) {
    private data class Revision<T>(val number: Long, val value: T)
    private val stateLock = Any()
    private val writeLock = Mutex()
    private val signals = Channel<Unit>(Channel.CONFLATED)
    private var latest: Revision<T>? = null
    private var closed = false
    @Volatile private var written = 0L
    @Volatile private var lastFailure: Exception? = null

    init { require(settleMillis > 0) }

    private val worker = scope.launch {
        while (signals.receiveCatching().isSuccess) {
            var draining = false
            while (true) {
                val next = withTimeoutOrNull(settleMillis) { signals.receiveCatching() } ?: break
                if (next.isClosed) { draining = true; break }
            }
            try { flush() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { runCatching { onFailure(failure) } }
            if (draining) break
        }
    }

    /** Never performs storage IO or waits for an in-flight write. */
    fun submit(value: T): Boolean = synchronized(stateLock) {
        if (closed) return@synchronized false
        latest = Revision((latest?.number ?: 0) + 1, value)
        signals.trySend(Unit).isSuccess
    }

    /** A barrier for backup: all values submitted before this call become durable or it throws. */
    suspend fun flush() = withContext(ioDispatcher) {
        writeLock.withLock {
            val revision = synchronized(stateLock) { latest } ?: return@withLock
            if (revision.number <= written) return@withLock
            try {
                persist(revision.value)
                written = revision.number
                lastFailure = null
            } catch (failure: Exception) {
                lastFailure = failure
                throw failure
            }
        }
    }

    /** Closing wakes the worker immediately, bypassing the remaining debounce delay. */
    suspend fun closeAndFlush() {
        synchronized(stateLock) { closed = true; signals.close() }
        worker.join()
        val expected = synchronized(stateLock) { latest?.number ?: 0 }
        if (written < expected) throw lastFailure ?: IllegalStateException("Settings writer stopped before saving the latest value")
    }
}
