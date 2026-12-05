package com.pebblentn.app.notification.icon

import com.pebblentn.app.rules.LayeredRules
import com.pebblentn.app.rules.RulesetCodec
import org.junit.Assert.assertEquals
import org.junit.Test

/** A resource small icon is recognised by its name (#156, HERE WeGo). */
class SmallIconNamesTest {

    private val here = "com.here.app.maps"
    private val candidates = mapOf("notification_left_turn" to "LEFT", "notification_right_exit" to "SLIGHT_RIGHT")

    private fun name(entry: String, pkg: String = here, type: String = "drawable") = SmallIconNames.ResourceName(pkg, type, entry)

    @Test
    fun aCandidateDrawableOfThePostingAppIsAnExactMatch() {
        val match = SmallIconNames.match(name("notification_left_turn"), candidates, listOf(here))
        assertEquals(IconMatch.Matched("notification_left_turn", "LEFT", 0.0, null, SmallIconNames.SOURCE), match)
        assertEquals("notification_left_turn 0.0 (small icon, by name)", match.diagnostic)
    }

    @Test
    fun theAppLogoIsNotATurn() {
        val match = SmallIconNames.match(name("ic_notification_logo"), candidates, listOf(here))
        assertEquals(IconMatch.NoMatch("small icon ic_notification_logo is not a turn"), match)
    }

    @Test
    fun aDrawableOfAnotherPackageNeverMatchesEvenWithTheSameName() {
        val match = SmallIconNames.match(name("notification_left_turn", pkg = "com.example.other"), candidates, listOf(here))
        assertEquals(IconMatch.NoMatch("small icon from another package"), match)
    }

    @Test
    fun aMipmapIsNotATurnDrawable() {
        val match = SmallIconNames.match(name("notification_left_turn", type = "mipmap"), candidates, listOf(here))
        assertEquals(IconMatch.NoMatch("small icon is a mipmap"), match)
    }

    @Test
    fun theFamilyRootPackageIsAccepted() {
        val match = SmallIconNames.match(name("notification_right_exit", pkg = here), candidates, listOf("com.example.fork", here))
        assertEquals("SLIGHT_RIGHT", (match as IconMatch.Matched).maneuver)
    }

    @Test
    fun theBundledHereWegoRulesMapItsSmallIconNames() {
        val rules = RulesetCodec.parse(javaClass.getResourceAsStream("/rules/bundled/here-wego/any.json")!!.bufferedReader().readText()).rules
        val bundled = IconCandidates.forPackage(LayeredRules(bundled = rules), here)
        // The names HERE WeGo 4.22 builds as "notification_" + snake_case(maneuver action).
        for ((entry, maneuver) in listOf(
            "notification_left_turn" to "LEFT",
            "notification_slight_right_turn" to "SLIGHT_RIGHT",
            "notification_right_roundabout_exit2" to "ROUNDABOUT",
            "notification_arrive" to "ARRIVE",
        )) {
            assertEquals(entry, maneuver, (SmallIconNames.match(name(entry), bundled, listOf(here)) as IconMatch.Matched).maneuver)
        }
    }
}
