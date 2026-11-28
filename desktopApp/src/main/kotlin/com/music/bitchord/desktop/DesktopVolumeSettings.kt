package com.music.bitchord.desktop

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicBoolean

/** Volume changes affect playback immediately; only their persistence is coalesced. */
internal object DesktopVolumeSettings {
    private val installed = AtomicBoolean()
    private val writer = DesktopDebouncedWriter<Float>(
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        onFailure = {
            DesktopPlayerHost.messages.value = "Volume could not be saved. Your current playback volume is still active."
            DesktopTrackLog.log("Volume persistence failed: ${it.javaClass.simpleName}")
        },
        persist = { DesktopPersistence().saveString("volume", it.toString()) },
    )

    fun save(value: Float) { if (value.isFinite()) writer.submit(value.coerceIn(0f, 1f)) }
    suspend fun flush() = writer.flush()

    fun installShutdownHook() {
        if (!installed.compareAndSet(false, true)) return
        Runtime.getRuntime().addShutdownHook(Thread({
            runCatching { runBlocking { withTimeout(5_000) { writer.closeAndFlush() } } }
                .onFailure { DesktopTrackLog.log("Volume shutdown flush failed: ${it.javaClass.simpleName}") }
        }, "bitchord-volume-flush"))
    }
}
