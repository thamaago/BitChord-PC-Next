package com.music.bitchord.download

import java.security.MessageDigest

/** A filesystem-safe identity, independent of display metadata and JVM hashCode. */
fun downloadStorageKey(id: String): String = MessageDigest.getInstance("SHA-256")
    .digest(id.toByteArray(Charsets.UTF_8))
    .joinToString("") { "%02x".format(it.toInt() and 0xff) }

/** Leave room for the identity, extension and temporary-file suffix on UTF-8 filesystems. */
fun downloadDisplayStem(value: String): String = buildString {
    var bytes = 0
    val points = value.codePoints().iterator()
    while (points.hasNext()) {
        val point = points.nextInt()
        val size = when { point <= 0x7f -> 1; point <= 0x7ff -> 2; point <= 0xffff -> 3; else -> 4 }
        if (bytes + size > 160) break
        appendCodePoint(point)
        bytes += size
    }
}.trimEnd()
