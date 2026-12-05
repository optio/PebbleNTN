package com.pebblentn.app.notification.icon

import android.app.Notification
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import androidx.test.core.app.ApplicationProvider
import com.pebblentn.app.R
import com.pebblentn.app.rules.Condition
import com.pebblentn.app.rules.ConditionOperator
import com.pebblentn.app.rules.LayeredRules
import com.pebblentn.app.rules.ManeuverMapExtractor
import com.pebblentn.app.rules.Rule
import com.pebblentn.app.rules.RuleOutput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/**
 * The large icon comes first (#74); without a matching one, the small icon is tried (#156). The
 * posting app is this test app, whose own maneuver drawables stand in for a navigation app's.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RuleDrivenLargeIconRecognizerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val posting = context.packageName

    private fun rules(vararg pairs: Pair<String, String>) = LayeredRules(bundled = listOf(
        Rule(
            id = "icons", enabled = true, priority = 100, packageNames = listOf(posting),
            conditions = listOf(Condition("title", ConditionOperator.EXISTS)),
            output = RuleOutput(maneuver = ManeuverMapExtractor(field = IconCandidates.FIELD, mapping = mapOf(*pairs), default = "UNKNOWN")),
        ),
    ))

    private val turns = rules("ic_maneuver_left" to "LEFT", "ic_maneuver_right" to "RIGHT")

    private fun recognizer(rules: LayeredRules) = RuleDrivenLargeIconRecognizer(context, { rules })

    private fun notification(small: Int, large: Int? = null): Notification =
        Notification.Builder(context, "test").setSmallIcon(small).apply {
            if (large != null) setLargeIcon(Icon.createWithBitmap(BitmapFactory.decodeResource(context.resources, large)))
        }.build()

    @Test
    fun withoutALargeIconTheSmallIconMatchesByName() {
        val match = recognizer(turns).recognize(posting, notification(small = R.drawable.ic_maneuver_left))
        assertEquals(IconMatch.Matched("ic_maneuver_left", "LEFT", 0.0, null, SmallIconNames.SOURCE), match)
    }

    @Test
    fun aSmallIconThatIsNotATurnSaysBothIconsWereLookedAt() {
        val match = recognizer(turns).recognize(posting, notification(small = R.drawable.ic_maneuver_unknown))
        assertEquals("no match: no large icon; small icon ic_maneuver_unknown is not a turn", match?.diagnostic)
    }

    @Test
    fun aMatchingLargeIconWinsOverTheSmallIcon() {
        val match = recognizer(turns).recognize(posting, notification(small = R.drawable.ic_maneuver_left, large = R.drawable.ic_maneuver_right))
        assertEquals("RIGHT", (match as IconMatch.Matched).maneuver)
        assertNull(match.source)
    }

    @Test
    fun aLargeIconThatDoesNotMatchKeepsItsReasonWhenTheSmallIconIsNoTurnEither() {
        val match = recognizer(turns).recognize(posting, notification(small = R.drawable.ic_maneuver_unknown, large = R.drawable.ic_maneuver_roundabout))
        assertEquals(true, match is IconMatch.NoMatch && match.reason.startsWith("closest"))
    }

    @Test
    fun aPackageWithoutAnIconRuleReadsNoIcon() {
        val match = recognizer(LayeredRules(bundled = emptyList())).recognize(posting, notification(small = R.drawable.ic_maneuver_left))
        assertNull(match)
    }

    @Test
    fun anUnresolvableSmallIconIsReported() {
        val none = RuleDrivenLargeIconRecognizer(context, { turns }, smallIconResources = { null })
        assertEquals("no match: no large icon; small icon not found", none.recognize(posting, notification(small = R.drawable.ic_maneuver_left))?.diagnostic)
    }
}
