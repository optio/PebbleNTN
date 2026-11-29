package com.pebblentn.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * What one connection log entry records (#149, REQ-DEBUG-017): the moments that decide whether
 * notifications can reach the app at all.
 */
enum class ConnectionEvent {
    /** The app's process started (a cold start, or a restart after the system killed it). */
    PROCESS_START,

    /** The system connected the notification listener. */
    LISTENER_CONNECTED,

    /** The system disconnected the notification listener; a rebind was requested. */
    LISTENER_DISCONNECTED,

    /** After a connect, the ongoing notifications of enabled apps were read again ([ConnectionLogEntry.count] of them). */
    ACTIVE_REPLAYED,

    /** The user tapped Reconnect notification access. */
    USER_RECONNECT,
}

/**
 * One connection log entry: a time, an event and, for [ConnectionEvent.ACTIVE_REPLAYED], a count.
 * There is deliberately no text field, so the log can go into the privacy-safe export as it is: no
 * package name, notification key or content.
 */
@Serializable
data class ConnectionLogEntry(
    val timeMillis: Long,
    val event: ConnectionEvent,
    val count: Int? = null,
)

/** Where the log is kept between process starts. */
interface ConnectionLogStorage {
    fun read(): String?
    fun write(value: String)
}

/** [ConnectionLogStorage] in the app's private shared preferences (the app disables backup). */
class SharedPreferencesConnectionLogStorage(context: Context) : ConnectionLogStorage {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun read(): String? = prefs.getString(KEY, null)

    override fun write(value: String) {
        prefs.edit().putString(KEY, value).apply()
    }

    private companion object {
        const val PREFS = "connection_log"
        const val KEY = "entries"
    }
}

/**
 * The connection log (#149, REQ-DEBUG-017): the last [capacity] listener connects and disconnects,
 * process starts, replays and user reconnects. Unlike the driving log it is kept in storage, because
 * the moment it must explain is the app being killed or disconnected mid-drive: a log in memory would
 * die with the process. An unreadable stored log starts empty rather than failing.
 */
class ConnectionLogRepository(
    private val storage: ConnectionLogStorage,
    private val capacity: Int = DEFAULT_CAPACITY,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    init {
        require(capacity > 0) { "capacity must be positive, was $capacity" }
    }

    private val serializer = ListSerializer(ConnectionLogEntry.serializer())
    private val json = Json { ignoreUnknownKeys = true }
    private var entries: ArrayDeque<ConnectionLogEntry>? = null

    @Synchronized
    fun record(event: ConnectionEvent, count: Int? = null) {
        val log = loaded()
        if (log.size >= capacity) log.removeFirst()
        log.addLast(ConnectionLogEntry(clock(), event, count))
        runCatching { storage.write(json.encodeToString(serializer, log.toList())) }
    }

    /** Every entry, oldest first. */
    @Synchronized
    fun snapshot(): List<ConnectionLogEntry> = loaded().toList()

    private fun loaded(): ArrayDeque<ConnectionLogEntry> = entries ?: run {
        val stored = runCatching { storage.read()?.let { json.decodeFromString(serializer, it) } }.getOrNull().orEmpty()
        ArrayDeque(stored.takeLast(capacity)).also { entries = it }
    }

    companion object {
        const val DEFAULT_CAPACITY = 300
    }
}
