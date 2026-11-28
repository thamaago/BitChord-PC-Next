package com.music.bitchord.data.stats

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/** Undo record published before either store changes; retained until both stores commit. */
internal class RestoreJournal(
    private val file: File,
    private val syncDirectory: (File) -> Unit,
) {
    private val temporary get() = File(file.parentFile, "${file.name}.tmp")

    fun recover(rollback: (ByteArray) -> Unit) {
        if (!file.exists()) return
        rollback(file.readBytes())
        finish()
    }

    fun restore(previous: ByteArray, publish: () -> Unit, rollback: (ByteArray) -> Unit) {
        check(!file.exists()) { "An earlier restore still needs recovery" }
        check(file.parentFile.isDirectory || file.parentFile.mkdirs()) { "Could not create restore journal directory" }
        temporary.outputStream().use { output ->
            output.write(previous)
            output.fd.sync()
        }
        // Same-directory atomic publication: a truncated temporary file is never an undo record.
        Files.move(temporary.toPath(), file.toPath(), REPLACE_EXISTING, ATOMIC_MOVE)
        syncDirectory(file.parentFile)
        try {
            publish()
        } catch (failure: Exception) {
            try {
                rollback(previous)
                finish()
            } catch (recoveryFailure: Exception) {
                failure.addSuppressed(recoveryFailure)
                // Startup retries this exact undo record before opening consumers.
            }
            throw failure
        }
        finish()
    }

    private fun finish() {
        check(file.delete()) { "Could not retire restore journal" }
        syncDirectory(file.parentFile)
    }
}
