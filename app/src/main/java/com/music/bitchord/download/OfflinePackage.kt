package com.music.bitchord.download

import java.io.File
import java.util.UUID

/** A private attempt directory is published only when its playlist is recorded. */
internal fun newOfflinePackage(filesDir: File, id: String): File {
    val root = File(File(filesDir, "offline-hls"), "${downloadStorageKey(id)}-${UUID.randomUUID()}")
    check(root.mkdirs()) { "Could not create offline package" }
    return root
}
