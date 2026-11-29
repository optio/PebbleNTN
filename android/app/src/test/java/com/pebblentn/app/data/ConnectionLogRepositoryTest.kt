package com.pebblentn.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** #149, REQ-DEBUG-017: the connection log survives a process restart and stays bounded. */
class ConnectionLogRepositoryTest {

    private class MemoryStorage(var value: String? = null) : ConnectionLogStorage {
        var writes = 0
        override fun read(): String? = value
        override fun write(value: String) {
            this.value = value
            writes++
        }
    }

    private class FailingStorage : ConnectionLogStorage {
        override fun read(): String? = throw IllegalStateException("disk gone")
        override fun write(value: String) = throw IllegalStateException("disk gone")
    }

    @Test
    fun entriesAreKeptInOrderWithTimeAndCount() {
        var now = 100L
        val log = ConnectionLogRepository(MemoryStorage(), clock = { now++ })
        log.record(ConnectionEvent.PROCESS_START)
        log.record(ConnectionEvent.LISTENER_CONNECTED)
        log.record(ConnectionEvent.ACTIVE_REPLAYED, count = 2)

        assertEquals(
            listOf(
                ConnectionLogEntry(100, ConnectionEvent.PROCESS_START),
                ConnectionLogEntry(101, ConnectionEvent.LISTENER_CONNECTED),
                ConnectionLogEntry(102, ConnectionEvent.ACTIVE_REPLAYED, 2),
            ),
            log.snapshot(),
        )
    }

    @Test
    fun aNewProcessReadsWhatTheKilledOneWrote() {
        val storage = MemoryStorage()
        ConnectionLogRepository(storage, clock = { 1 }).apply {
            record(ConnectionEvent.LISTENER_CONNECTED)
            record(ConnectionEvent.LISTENER_DISCONNECTED)
        }

        val restarted = ConnectionLogRepository(storage, clock = { 2 })
        restarted.record(ConnectionEvent.PROCESS_START)

        assertEquals(
            listOf(ConnectionEvent.LISTENER_CONNECTED, ConnectionEvent.LISTENER_DISCONNECTED, ConnectionEvent.PROCESS_START),
            restarted.snapshot().map { it.event },
        )
    }

    @Test
    fun theOldestEntryDropsAtCapacityIncludingAfterARestart() {
        val storage = MemoryStorage()
        var now = 0L
        val log = ConnectionLogRepository(storage, capacity = 3, clock = { now++ })
        repeat(5) { log.record(ConnectionEvent.LISTENER_CONNECTED) }
        assertEquals(listOf(2L, 3L, 4L), log.snapshot().map { it.timeMillis })

        val smaller = ConnectionLogRepository(storage, capacity = 2, clock = { 99 })
        assertEquals(listOf(3L, 4L), smaller.snapshot().map { it.timeMillis })
    }

    @Test
    fun anUnreadableStoredLogStartsEmpty() {
        val log = ConnectionLogRepository(MemoryStorage("not json"), clock = { 7 })
        assertTrue(log.snapshot().isEmpty())
        log.record(ConnectionEvent.PROCESS_START)
        assertEquals(1, log.snapshot().size)
    }

    @Test
    fun aFailingStorageNeverBreaksRecording() {
        val log = ConnectionLogRepository(FailingStorage(), clock = { 7 })
        log.record(ConnectionEvent.LISTENER_DISCONNECTED)
        assertEquals(listOf(ConnectionEvent.LISTENER_DISCONNECTED), log.snapshot().map { it.event })
    }
}
