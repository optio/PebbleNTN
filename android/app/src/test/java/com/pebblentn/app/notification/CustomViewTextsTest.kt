package com.pebblentn.app.notification

import android.app.Notification
import com.pebblentn.app.rules.SnapshotFields
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A custom notification layout's texts (#128): naming, capping, rule fields and failures. */
@RunWith(RobolectricTestRunner::class)
class CustomViewTextsTest {

    private val names = mapOf(1 to "text", 2 to "main_instruction")

    @Test
    fun textsAreKeyedByIdNameInLayoutOrder() {
        val keyed = CustomViewTexts.keyed(listOf("1" to "NOR", "2" to " in 3 minutes ")) { names[it] }
        assertEquals(listOf("text" to "NOR", "main_instruction" to "in 3 minutes"), keyed.toList())
    }

    @Test
    fun aTextWithoutANameOrARepeatedNameIsKeptByPosition() {
        val keyed = CustomViewTexts.keyed(listOf("1" to "NOR", null to "Platform 2", "1" to "BAK", "99" to "x")) { names[it] }
        assertEquals(listOf("text" to "NOR", "text1" to "Platform 2", "text2" to "BAK", "text3" to "x"), keyed.toList())
    }

    @Test
    fun textsAreCappedInCountAndLength() {
        val many = (0 until 40).map { null to "t".repeat(500) }
        val keyed = CustomViewTexts.keyed(many) { null }
        assertEquals(CustomViewTexts.MAX_TEXTS, keyed.size)
        assertTrue(keyed.values.all { it.length == CustomViewTexts.MAX_LENGTH })
    }

    @Test
    fun rulesReadOneTextByNameOrAllJoinedAndCombinedTextIncludesThem() {
        val snap = NotificationSnapshot(
            packageName = "com.thetransitapp.droid",
            notificationId = 1,
            title = "Transit GO",
            customViewTexts = linkedMapOf("text" to "NOR", "main_instruction" to "in 3 minutes"),
        )
        assertEquals("in 3 minutes", SnapshotFields.resolve(snap, "customView.main_instruction"))
        assertNull(SnapshotFields.resolve(snap, "customView.missing"))
        assertEquals("NOR in 3 minutes", SnapshotFields.resolve(snap, "customViewText"))
        assertEquals("Transit GO NOR in 3 minutes", snap.combinedText)
        assertNull(SnapshotFields.resolve(snap.copy(customViewTexts = null), "customViewText"))
    }

    @Test
    fun aReaderFailureMeansNoTextsNotALostNotification() {
        val notification = Notification()
        val failing = CustomViewTextReader { _, _ -> error("inflate failed") }
        val snap = NotificationSnapshotFactory.create("p", 1, 0, notification, customViewReader = failing)
        assertNull(snap.customViewTexts)
        val empty = CustomViewTextReader { _, _ -> emptyMap() }
        assertNull(NotificationSnapshotFactory.create("p", 1, 0, notification, customViewReader = empty).customViewTexts)
        val reading = CustomViewTextReader { _, _ -> mapOf("main_instruction" to "in 3 minutes") }
        assertEquals("in 3 minutes", NotificationSnapshotFactory.create("p", 1, 0, notification, customViewReader = reading).customViewTexts!!["main_instruction"])
    }

    @Test
    fun aNotificationWithoutACustomLayoutIsNotRead() {
        val reader = RemoteViewsTextReader(org.robolectric.RuntimeEnvironment.getApplication())
        assertNull(reader.read("p", Notification()))
    }

    @Test
    fun aCustomLayoutIsAppliedAndItsTextsReadByIdName() {
        val context = org.robolectric.RuntimeEnvironment.getApplication()
        // A framework layout made of RemoteViews-safe classes only: one TextView, id text1.
        val views = android.widget.RemoteViews("android", android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "in 3 minutes")
        }
        @Suppress("DEPRECATION")
        val notification = Notification().apply { contentView = views }
        val texts = RemoteViewsTextReader(context).read("android", notification)
        assertEquals(mapOf("text1" to "in 3 minutes"), texts)
    }
}
