package com.pebblentn.app.notification

import org.junit.Assert.assertEquals
import org.junit.Test

/** #149: what the listener reads again on connect. */
class ActiveNotificationReplayTest {

    private data class Active(val name: String, val ongoing: Boolean, val postTime: Long)

    private fun select(vararg active: Active) =
        ActiveNotificationReplay.select(active.toList(), { it.ongoing }, { it.postTime }).map { it.name }

    @Test
    fun onlyOngoingNotificationsAreReplayedOldestFirst() {
        val replayed = select(
            Active("navigation", ongoing = true, postTime = 300),
            Active("old arrival card", ongoing = false, postTime = 100),
            Active("music", ongoing = true, postTime = 200),
        )
        assertEquals(listOf("music", "navigation"), replayed)
    }

    @Test
    fun nothingActiveReplaysNothing() {
        assertEquals(emptyList<String>(), select())
        assertEquals(emptyList<String>(), select(Active("traffic alert", ongoing = false, postTime = 1)))
    }
}
