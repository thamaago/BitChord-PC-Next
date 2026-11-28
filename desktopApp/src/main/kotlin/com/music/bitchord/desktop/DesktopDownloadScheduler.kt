package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface DesktopDownloadState {
    data object Queued : DesktopDownloadState
    data class Running(val fraction: Float) : DesktopDownloadState
    data class Failed(val reason: String) : DesktopDownloadState
}

data class DesktopDownloadItem(val song: Song, val state: DesktopDownloadState, val sequence: Long)

/** One scheduler owns queue state; each transfer has its own cancellable job. */
internal class DesktopDownloadScheduler(
    private val scope: CoroutineScope,
    private val onSaved: (Song) -> Unit = {},
    private val prepare: (Song) -> Song? = { it },
    private val transfer: suspend (Song, (Long, Long?) -> Unit) -> Result<Song>,
) {
    private val lock = Any()
    private val pending = LinkedHashMap<String, DesktopDownloadItem>()
    private val running = LinkedHashMap<String, Job>()
    private val committing = HashSet<String>()
    private var sequence = 0L
    private var workers = 0
    private val _active = MutableStateFlow<Map<String, DesktopDownloadItem>>(emptyMap())
    val active: StateFlow<Map<String, DesktopDownloadItem>> = _active
    private val _finished = MutableSharedFlow<Song>(extraBufferCapacity = 64)
    val finished: SharedFlow<Song> = _finished

    fun enqueue(song: Song) {
        if (song.videoId.isBlank()) return
        synchronized(lock) {
            val id = song.videoId
            if (id in pending || id in running) return
            val item = DesktopDownloadItem(song, DesktopDownloadState.Queued, ++sequence)
            pending[id] = item
            _active.value = _active.value + (id to item)
            ensureWorkers()
        }
    }

    fun enqueueAll(songs: List<Song>) = songs.forEach(::enqueue)

    fun cancel(videoId: String) {
        val job = synchronized(lock) {
            // Publication has started: keep ownership until the durable record is written.
            if (videoId in committing) return
            pending.remove(videoId)
            _active.value = _active.value - videoId
            running.remove(videoId)
        }
        job?.cancel()
    }

    fun cancelAll() = synchronized(lock) { _active.value.keys.toList() }.forEach(::cancel)

    fun clearFinished() = synchronized(lock) {
        _active.value = _active.value.filterValues { it.state !is DesktopDownloadState.Failed }
    }

    fun retry(videoId: String) {
        val song = synchronized(lock) { _active.value[videoId]?.song } ?: return
        enqueue(song)
    }

    /** Called under lock, including when the last worker retires. */
    private fun ensureWorkers() {
        val starting = (minOf(WORKERS, pending.size + running.size) - workers).coerceAtLeast(0)
        workers += starting
        repeat(starting) { scope.launch { work() } }
    }

    private suspend fun work() {
        var retired = false
        try {
            while (true) {
                val job = synchronized(lock) {
                    val item = pending.values.firstOrNull()
                    if (item == null) {
                        // Empty-check and retirement are atomic with enqueue.
                        workers--
                        retired = true
                        null
                    } else {
                        val id = item.song.videoId
                        pending.remove(id)
                        lateinit var attempt: Job
                        attempt = scope.launch(start = CoroutineStart.LAZY) {
                            var transferItem = item
                            try {
                                val prepared = prepare(item.song)
                                currentCoroutineContext().ensureActive()
                                if (prepared == null) {
                                    synchronized(lock) {
                                        if (running[id] === attempt) _active.value = _active.value - id
                                    }
                                    return@launch
                                }
                                transferItem = item.copy(song = prepared)
                                val result = transfer(prepared) { downloaded, total ->
                                    synchronized(lock) {
                                        if (running[id] === attempt) {
                                            val fraction = if (total != null && total > 0L)
                                                (downloaded.toDouble() / total).toFloat().coerceIn(0f, 1f) else 0f
                                            _active.value = _active.value + (id to transferItem.copy(state = DesktopDownloadState.Running(fraction)))
                                        }
                                    }
                                }
                                complete(transferItem, attempt, result)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (failure: Exception) {
                                complete(transferItem, attempt, Result.failure(failure))
                            } finally {
                                synchronized(lock) {
                                    if (running[id] === attempt) {
                                        running.remove(id)
                                        if (_active.value[id]?.state is DesktopDownloadState.Running)
                                            _active.value = _active.value - id
                                    }
                                }
                            }
                        }
                        running[id] = attempt
                        _active.value = _active.value + (id to item.copy(state = DesktopDownloadState.Running(0f)))
                        attempt
                    }
                } ?: return
                job.start()
                job.join()
            }
        } finally {
            if (!retired) synchronized(lock) {
                workers--
                if (scope.coroutineContext[Job]?.isActive != false) ensureWorkers()
            }
        }
    }

    private fun complete(item: DesktopDownloadItem, attempt: Job, result: Result<Song>) {
        val id = item.song.videoId
        synchronized(lock) {
            if (running[id] !== attempt) return
            committing.add(id)
        }
        try {
            // Disk/vault latency must not hold the queue lock used by UI actions.
            result.getOrNull()?.let { saved ->
                onSaved(saved)
            }
            synchronized(lock) {
                result.fold(
                    onSuccess = { saved ->
                        _active.value = _active.value - id
                        _finished.tryEmit(saved)
                    },
                    onFailure = { cause ->
                        if (cause !is CancellationException) {
                            _active.value = _active.value + (id to item.copy(state = DesktopDownloadState.Failed(
                                cause.message?.takeIf(String::isNotBlank) ?: "The download did not finish",
                            )))
                        }
                    },
                )
            }
        } finally {
            synchronized(lock) { committing.remove(id) }
        }
    }

    companion object { const val WORKERS = 4 }
}

