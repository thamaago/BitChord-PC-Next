package com.music.bitchord.desktop

import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class DesktopManifestStreamingTest {
    private fun box(type: String, payload: ByteArray): ByteArray =
        ByteBuffer.allocate(8 + payload.size).putInt(8 + payload.size).put(type.toByteArray()).put(payload).array()

    private fun fields(size: Int, vararg values: Pair<Int, Int>): ByteArray =
        ByteBuffer.allocate(size).apply { values.forEach { (offset, value) -> putInt(offset, value) } }.array()

    private fun init(): ByteArray = box("moov",
        box("trak", box("tkhd", fields(20, 12 to 1)) + box("mdia", box("mdhd", fields(20, 12 to 48000)))) +
            box("mvex", box("trex", fields(24, 4 to 1, 12 to 1024, 16 to 4))))

    private fun moof(): ByteArray = box("moof", box("traf",
        box("tfhd", fields(8, 4 to 1)) + box("tfdt", fields(8, 4 to 123)) + box("trun", fields(8, 4 to 1))))

    @Test fun streamedIndexMatchesExistingFragmentedMp4Layout() {
        val original = init() + moof() + box("mdat", byteArrayOf(1, 2, 3, 4)) +
            moof() + box("mdat", byteArrayOf(5, 6, 7, 8))
        val file = Files.createTempFile("stream-index", ".m4a").toFile()
        try {
            file.writeBytes(original)
            val sink = ByteArrayOutputStream()
            DesktopManifestDownload.Mp4.writeWithSidx(file, sink)
            val result = sink.toByteArray()
            assertArrayEquals(DesktopManifestDownload.Mp4.withSidx(original), result)
            val sidx = DesktopManifestDownload.Mp4.boxes(result).first { it.type == "sidx" }
            assertEquals(2, result[sidx.offset + 39].toInt())
            assertEquals(1024L, DesktopManifestDownload.Mp4.u32(result, sidx.offset + 44))
        } finally { file.delete() }
    }

    @Test fun explicitSampleDurationsAnd64BitDecodeTimeArePreserved() {
        val decodeTime = ByteBuffer.allocate(12).putInt(1 shl 24).putLong(123456789012L).array()
        val fragment = box("moof", box("traf", box("tfhd", fields(8, 4 to 1)) +
            box("tfdt", decodeTime) + box("trun", fields(24, 0 to 0x300, 4 to 2, 8 to 1024, 12 to 4, 16 to 2048, 20 to 4))))
        val bytes = init() + fragment + box("mdat", ByteArray(8))
        val file = Files.createTempFile("explicit-index", ".m4a").toFile()
        try {
            file.writeBytes(bytes)
            val sink = ByteArrayOutputStream()
            DesktopManifestDownload.Mp4.writeWithSidx(file, sink)
            assertArrayEquals(DesktopManifestDownload.Mp4.withSidx(bytes), sink.toByteArray())
        } finally { file.delete() }
    }

    @Test fun cancellationDuringCopyIsPropagated() {
        val file = Files.createTempFile("cancel-index", ".m4a").toFile()
        try {
            file.writeBytes(init() + moof() + box("mdat", ByteArray(8)))
            val sink = ByteArrayOutputStream()
            assertThrows(kotlinx.coroutines.CancellationException::class.java) {
                DesktopManifestDownload.Mp4.writeWithSidx(file, sink) {
                    if (sink.size() > 0) throw kotlinx.coroutines.CancellationException("cancel copy")
                }
            }
            assertTrue(sink.size() < file.length() + 52L)
        } finally { file.delete() }
    }

    @Test fun payloadLargerThanTestHeapIsCopiedInBoundedChunks() {
        val file = Files.createTempFile("large-stream-index", ".m4a").toFile()
        val prefix = init() + moof()
        val payloadSize = 96L * 1024 * 1024
        try {
            RandomAccessFile(file, "rw").use {
                it.write(prefix)
                it.writeInt((payloadSize + 8).toInt())
                it.write("mdat".toByteArray())
                it.setLength(prefix.size + 8 + payloadSize)
            }
            var count = 0L
            var largest = 0
            val sink = object : OutputStream() {
                override fun write(value: Int) { count++ }
                override fun write(bytes: ByteArray, offset: Int, length: Int) {
                    count += length
                    largest = maxOf(largest, length)
                }
            }
            DesktopManifestDownload.Mp4.writeWithSidx(file, sink)
            assertEquals(file.length() + 52L, count)
            assertTrue("payload writes must be buffered", largest <= 64 * 1024)
        } finally { file.delete() }
    }

    @Test fun anExistingIndexOrUnsupportedFileIsCopiedUnchanged() {
        for (bytes in listOf(init() + box("sidx", byteArrayOf()) + moof(), box("free", ByteArray(31)))) {
            val file = Files.createTempFile("existing-index", ".m4a").toFile()
            try {
                file.writeBytes(bytes)
                val sink = ByteArrayOutputStream()
                DesktopManifestDownload.Mp4.writeWithSidx(file, sink)
                assertArrayEquals(bytes, sink.toByteArray())
            } finally { file.delete() }
        }
    }
}
