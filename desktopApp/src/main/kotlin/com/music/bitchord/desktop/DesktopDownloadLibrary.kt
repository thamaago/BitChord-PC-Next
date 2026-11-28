package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Durable inventory owns completion; UI subscriptions are only a projection. */
internal class DesktopDownloadLibrary(
    initial: List<Song>,
    private val persist: (List<Song>) -> Unit,
) {
    private val lock = Any()
    private val _songs = MutableStateFlow(initial.distinctBy(Song::videoId))
    val songs: StateFlow<List<Song>> = _songs

    fun record(song: Song) = change { listOf(song) + it.filterNot { previous -> previous.videoId == song.videoId } }
    fun remove(videoId: String) = change { it.filterNot { song -> song.videoId == videoId } }
    fun reconcile(exists: (Song) -> Boolean) = change { it.filter(exists) }

    /** Check the file at the point of use; users can move it at any time. Call on IO. */
    fun prepareDownload(song: Song, exists: (Song) -> Boolean): Song? = synchronized(lock) {
        val recorded = _songs.value.firstOrNull { it.videoId == song.videoId }
        if (recorded != null) {
            if (exists(recorded)) return@synchronized null
            change { it.filterNot { previous -> previous.videoId == song.videoId } }
            // Search results and download rows may both carry the now-missing local path.
            return@synchronized song.copy(localPath = null, localUri = null)
        }
        song.takeIf { it.localPath == null }
    }

    private fun change(transform: (List<Song>) -> List<Song>) = synchronized(lock) {
        val next = transform(_songs.value)
        if (next != _songs.value) {
            persist(next) // Failure leaves the published state unchanged and can be retried.
            _songs.value = next
        }
    }
}
