package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

object DesktopDownloadQueue {
    internal const val WORKERS = DesktopDownloadScheduler.WORKERS
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistence = DesktopPersistence()
    private val library = DesktopDownloadLibrary(persistence.downloads()) {
        persistence.saveDownloads(it)
        persistence.preferences.flush()
    }
    private val scheduler = DesktopDownloadScheduler(
        scope, onSaved = library::record,
        prepare = { library.prepareDownload(it, DesktopDownloadManager::isSaved) },
    ) { song, progress ->
        DesktopDownloadManager.download(song, onProgress = progress)
    }
    val active get() = scheduler.active
    val finished get() = scheduler.finished
    val saved get() = library.songs
    fun forget(videoId: String) = library.remove(videoId)
    fun reconcile() = library.reconcile(DesktopDownloadManager::isSaved)
    fun enqueue(song: Song) = scheduler.enqueue(song)
    fun enqueueAll(songs: List<Song>) = scheduler.enqueueAll(songs)
    fun cancel(videoId: String) = scheduler.cancel(videoId)
    fun cancelAll() = scheduler.cancelAll()
    fun clearFinished() = scheduler.clearFinished()
    fun retry(videoId: String) = scheduler.retry(videoId)
}
