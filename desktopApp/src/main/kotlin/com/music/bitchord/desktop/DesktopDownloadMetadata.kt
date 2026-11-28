package com.music.bitchord.desktop

import com.music.bitchord.data.model.Song
import java.nio.file.Paths

/** Storage names are opaque: use the recorded Song when scanning a downloaded file. */
internal fun downloadedMetadataByPath(songs: List<Song>): Map<String, Song> = songs.mapNotNull { song ->
    song.localPath?.let { runCatching { Paths.get(it).toAbsolutePath().normalize().toString() }.getOrNull() }
        ?.let { it to song }
}.toMap()
