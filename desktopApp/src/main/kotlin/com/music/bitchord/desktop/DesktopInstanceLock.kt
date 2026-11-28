package com.music.bitchord.desktop

import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption.CREATE
import java.nio.file.StandardOpenOption.WRITE

/** Held for the lifetime of the process; a second instance cannot overwrite restored settings. */
internal class DesktopInstanceLock private constructor(private val channel: FileChannel, private val lock: FileLock) : AutoCloseable {
    override fun close() {
        try { lock.release() } finally { channel.close() }
    }
    companion object {
        fun acquire(path: Path): DesktopInstanceLock? {
            Files.createDirectories(path.parent)
            val channel = FileChannel.open(path, CREATE, WRITE)
            try {
                val lock = try { channel.tryLock() } catch (_: OverlappingFileLockException) { null }
                if (lock == null) { channel.close(); return null }
                return DesktopInstanceLock(channel, lock)
            } catch (failure: Throwable) { channel.close(); throw failure }
        }
    }
}
