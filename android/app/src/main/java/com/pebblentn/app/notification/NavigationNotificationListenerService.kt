package com.pebblentn.app.notification

import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.pebblentn.app.PebbleNtnApplication
import com.pebblentn.app.data.ConnectionEvent
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * The system notification listener (REQ-ANDROID-002). Deliberately thin: it extracts only the
 * package name (and, for posts, the metadata post time) and delegates to [NotificationDispatcher],
 * which applies the allowlist **before** any content could be read (REQ-ANDROID-003). No permanent
 * foreground service is used.
 *
 * #149 (REQ-ANDROID-012): on connect it reads the ongoing notifications again (a navigation already
 * running is picked up at once), on disconnect it asks the system to rebind, and both are written to
 * the connection log so a silent drive can be explained from a diagnostics export.
 */
class NavigationNotificationListenerService : NotificationListenerService() {

    private val container
        get() = (application as PebbleNtnApplication).container

    private val dispatcher: NotificationDispatcher
        get() = container.notificationDispatcher

    override fun onListenerConnected() {
        super.onListenerConnected()
        container.connectionLog.record(ConnectionEvent.LISTENER_CONNECTED)
        container.onListenerConnected()
        replayActive()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        container.connectionLog.record(ConnectionEvent.LISTENER_DISCONNECTED)
        // The documented way back: without it the app stays deaf until the user reconnects by hand.
        runCatching { requestRebind(ComponentName(this, NavigationNotificationListenerService::class.java)) }
            .onFailure { Timber.w(it, "Notification listener rebind request failed") }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        post(sbn)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn ?: return
        dispatcher.onRemoved(sbn.packageName, sbn.key)
    }

    /** True when [sbn] passed the gate and was queued. */
    private fun post(sbn: StatusBarNotification): Boolean =
        // The snapshot lambda reads content; the dispatcher only invokes it if the package is
        // allowlisted, so content is never read for a disabled package (REQ-ANDROID-003).
        dispatcher.onPosted(sbn.packageName) {
            PostedNotification(
                snapshot = NotificationSnapshotFactory.create(sbn, container.largeIconRecognizer, container.customViewTextReader),
                notificationKey = sbn.key,
                tag = sbn.tag,
                receivedAtMillis = System.currentTimeMillis(),
            )
        }

    /**
     * Replays once the allowlist is loaded: after the system restarted a killed process, it connects
     * the listener before the cache is built, and the gate would then refuse every package.
     */
    private fun replayActive() {
        container.applicationScope.launch {
            container.enabledAppRepository.awaitCacheLoaded()
            val active = runCatching { activeNotifications?.toList() }
                .onFailure { Timber.w(it, "Active notifications unavailable after connect") }
                .getOrNull().orEmpty()
            val replay = ActiveNotificationReplay.select(active, { it.isOngoing }, { it.postTime })
            val eligible = replay.count { post(it) }
            container.connectionLog.record(ConnectionEvent.ACTIVE_REPLAYED, count = eligible)
        }
    }
}
