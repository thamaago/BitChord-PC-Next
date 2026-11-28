package com.music.bitchord.data.stats

import java.util.concurrent.atomic.AtomicLong

/** Orders disk publication and invalidates snapshots captured before a restore. */
internal class SnapshotWriteBarrier {
    data class Stamp(val epoch: Long, val sequence: Long)
    private val gate = Any()
    private val epoch = AtomicLong()
    private val sequence = AtomicLong()
    private val published = HashMap<String, Long>()

    // Lock-free so the state owner can capture a stamp without taking the IO lock.
    fun stamp() = Stamp(epoch.get(), sequence.incrementAndGet())

    fun write(key: String, stamp: Stamp, publish: () -> Unit): Boolean = synchronized(gate) {
        if (stamp.epoch != epoch.get() || stamp.sequence <= (published[key] ?: -1L)) return@synchronized false
        publish()
        published[key] = stamp.sequence
        true
    }

    fun <T> read(block: () -> T): T = synchronized(gate, block)

    /** The caller holds its state lock until its in-memory state also reflects the replacement. */
    fun replace(publish: () -> Unit) = synchronized(gate) {
        publish()
        epoch.incrementAndGet()
        published.clear()
    }
}
