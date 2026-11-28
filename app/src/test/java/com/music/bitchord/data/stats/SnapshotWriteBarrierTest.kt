package com.music.bitchord.data.stats

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

class SnapshotWriteBarrierTest {
    @Test fun aQueuedOldSnapshotCannotOverwriteRestoredData() {
        val barrier = SnapshotWriteBarrier()
        val old = barrier.stamp()
        var stored = "before"
        barrier.replace { stored = "restored" }
        assertFalse(barrier.write("month", old) { stored = "old" })
        assertEquals("restored", stored)
        assertTrue(barrier.write("month", barrier.stamp()) { stored = "new sample" })
        assertEquals("new sample", stored)
    }

    @Test fun restoreWaitsForAnInFlightWriteAndWinsPublication() {
        val barrier = SnapshotWriteBarrier()
        val pool = Executors.newFixedThreadPool(2)
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val restoreStarted = CountDownLatch(1)
        val old = barrier.stamp()
        var stored = "initial"
        try {
            val writing = pool.submit { barrier.write("month", old) {
                entered.countDown()
                check(release.await(5, TimeUnit.SECONDS))
                stored = "old"
            } }
            assertTrue(entered.await(5, TimeUnit.SECONDS))
            val restoring = pool.submit { restoreStarted.countDown(); barrier.replace { stored = "restored" } }
            assertTrue(restoreStarted.await(5, TimeUnit.SECONDS))
            release.countDown()
            writing.get(5, TimeUnit.SECONDS)
            restoring.get(5, TimeUnit.SECONDS)
            assertEquals("restored", barrier.read { stored })
        } finally { release.countDown(); pool.shutdownNow() }
    }

    @Test fun outOfOrderDispatchCannotPublishAnOlderSnapshot() {
        val barrier = SnapshotWriteBarrier()
        val old = barrier.stamp()
        val next = barrier.stamp()
        var stored = "initial"
        barrier.write("month", next) { stored = "newer" }
        assertFalse(barrier.write("month", old) { stored = "older" })
        assertEquals("newer", stored)
    }

    @Test fun aFailedReplacementDoesNotInvalidateTheCurrentEpoch() {
        val barrier = SnapshotWriteBarrier()
        val stamp = barrier.stamp()
        assertThrows(IllegalStateException::class.java) { barrier.replace { error("disk failure") } }
        assertTrue(barrier.write("month", stamp) { })
    }
}
