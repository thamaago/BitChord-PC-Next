package com.music.bitchord.desktop

import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.*

/** Opt-in, real decoder -> application's output sink, with gain zero and no network or accounts. */
class DesktopAudioOutputSmokeTest {
    @Test(timeout = 30_000)
    fun mutedLocalAudioDecodesWritesPausesAndReopensTheOutput() {
        org.junit.Assume.assumeTrue("Set BITCHORD_AUDIO_OUTPUT_SMOKE=1 for muted hardware output", System.getenv("BITCHORD_AUDIO_OUTPUT_SMOKE") == "1")
        val file = Files.createTempFile("bitchord-muted-output-", ".wav").toFile()
        val rate = 44_100
        val frames = rate / 3
        val pcm = ByteBuffer.allocate(frames * 4).order(ByteOrder.LITTLE_ENDIAN)
        repeat(frames) { frame ->
            val sample = (sin(2 * PI * 440 * frame / rate) * 12_000).toInt().toShort()
            pcm.putShort(sample); pcm.putShort(sample)
        }
        val sourceFormat = AudioFormat(rate.toFloat(), 16, 2, true, false)
        AudioInputStream(ByteArrayInputStream(pcm.array()), sourceFormat, frames.toLong()).use {
            AudioSystem.write(it, AudioFileFormat.Type.WAVE, file)
        }
        val sink = DesktopAudioSink().apply { gain = 0f }
        val decoder = DesktopAudioDecoder()
        try {
            val accepted = sink.open(DesktopPcmFormat(rate, 2, 4, isFloat = true)).getOrThrow()
            decoder.open(file.absolutePath, requested = accepted.copy(bytesPerSample = 4, isFloat = true)).getOrThrow()
            var written = 0L
            while (true) {
                val block = decoder.read() ?: break
                if (block.isEmpty()) continue
                val buffer = ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer()
                val samples = FloatArray(buffer.remaining())
                buffer.get(samples)
                val count = sink.write(samples, samples.size)
                assertTrue(count > 0, "The output did not accept decoded samples")
                written += count
            }
            sink.drain()
            assertTrue(written > 0)
            assertTrue(sink.framesPlayed() > 0, "The device did not advance its playback position")
            sink.pause(); sink.resume(); sink.flush(); sink.close()
            assertFalse(sink.isOpen)
            sink.open(accepted).getOrThrow()
            assertTrue(sink.write(FloatArray(accepted.channels * 2_048), accepted.channels * 2_048) > 0)
            sink.drain()
            println("Muted hardware output completed: ${accepted.sampleRate} Hz, ${accepted.channels} channels, $written decoded bytes; pause/resume/reopen completed")
        } finally { decoder.close(); sink.close(); file.delete() }
    }
}
