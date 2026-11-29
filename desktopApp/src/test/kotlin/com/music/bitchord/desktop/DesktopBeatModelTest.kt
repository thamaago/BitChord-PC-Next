package com.music.bitchord.desktop

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.music.bitchord.playback.smart.BeatTracker
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Whether the Beat This! */
class DesktopBeatModelTest {

    @Test
    fun `the beat model loads in this build`() {
        DesktopAnalysisRuntime.ensureStarted()
        if (!DesktopAnalysisRuntime.available) {
            println("analysis library unavailable — skipping")
            return
        }
        val model = File(DesktopAnalysisRuntime.modelPath(BeatTracker.MODEL_ASSET))
        assertTrue(model.isFile && model.length() > 0, "the model was not unpacked")

        val env = try {
            OrtEnvironment.getEnvironment()
        } catch (linkage: LinkageError) {
            println("onnxruntime native library unavailable on this platform (${linkage.message}) — skipping")
            return
        }

        val outcome = runCatching {
            val optLevels = listOf(
                OrtSession.SessionOptions.OptLevel.ALL_OPT,
                OrtSession.SessionOptions.OptLevel.BASIC_OPT,
                OrtSession.SessionOptions.OptLevel.NO_OPT,
            )
            var lastError: Throwable? = null
            for (level in optLevels) {
                val attempt = runCatching {
                    val options = OrtSession.SessionOptions().apply {
                        setIntraOpNumThreads(2)
                        setOptimizationLevel(level)
                    }
                    env.createSession(model.absolutePath, options).use { session ->
                        session.inputNames.first()
                    }
                }
                if (attempt.isSuccess) return@runCatching attempt.getOrThrow()
                lastError = attempt.exceptionOrNull()
            }
            throw (lastError ?: IllegalStateException("unknown ORT error"))
        }
        outcome.exceptionOrNull()?.let { println("beat model load failed: ${it.message}") }
        assertTrue(
            outcome.isSuccess,
            "the beat model would not load, so Automix has no meter: ${outcome.exceptionOrNull()?.message}",
        )
    }
}
