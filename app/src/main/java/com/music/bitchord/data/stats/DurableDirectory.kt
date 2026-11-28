package com.music.bitchord.data.stats

import android.system.Os
import android.system.OsConstants
import java.io.File

/** Persist directory entries as well as file contents before retiring the undo record. */
internal fun syncDirectory(directory: File) {
    check(directory.isDirectory) { "Missing restore directory" }
    val descriptor = Os.open(directory.absolutePath, OsConstants.O_RDONLY, 0)
    try {
        Os.fsync(descriptor)
    } finally {
        Os.close(descriptor)
    }
}
