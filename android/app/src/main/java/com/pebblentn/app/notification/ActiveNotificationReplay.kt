package com.pebblentn.app.notification

/**
 * Which posted notifications to read again when the listener (re)connects (#149, REQ-ANDROID-012).
 *
 * Android delivers `onNotificationPosted` only for posts made while the listener is connected, so a
 * navigation already running when the app starts, or when the system reconnects it, was missed until
 * the navigation app's next update. Only **ongoing** notifications are replayed: a navigation
 * notification is ongoing, while a leftover card in the shade (an old arrival or traffic alert) must
 * not start a navigation on the watch. Oldest first, so the newest post decides the state.
 */
object ActiveNotificationReplay {
    fun <T> select(active: List<T>, isOngoing: (T) -> Boolean, postTimeMillis: (T) -> Long): List<T> =
        active.filter(isOngoing).sortedBy(postTimeMillis)
}
