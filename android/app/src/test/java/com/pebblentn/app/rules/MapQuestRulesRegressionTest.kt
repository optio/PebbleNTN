package com.pebblentn.app.rules

import com.pebblentn.app.notification.NotificationSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rule regression for the bundled MapQuest rule (#159; AGENTS.md rule 14: rule changes require
 * fixtures + regression tests).
 *
 * MapQuest's guidance card: title = only the distance, text = the road of the next maneuver. The
 * turn is only in the large icon, so the arrow comes from `iconDrawable`, matched against
 * MapQuest's own drawables, UNKNOWN without a match.
 */
class MapQuestRulesRegressionTest {

    @Serializable
    private data class FixtureSnapshot(
        val title: String? = null,
        val text: String? = null,
        val iconDrawable: String? = null,
    )

    @Serializable
    private data class Expected(
        val matched: Boolean = true,
        val maneuver: String? = null,
        val distanceMeters: Int? = null,
        val ruleId: String? = null,
        val primaryText: String? = null,
    )

    @Serializable
    private data class Fixture(
        val name: String,
        val locale: String,
        val packageName: String,
        val source: String = "synthetic",
        val snapshot: FixtureSnapshot,
        val expected: Expected,
    )

    @Serializable
    private data class FixtureFile(val note: String = "", val fixtures: List<Fixture>)

    private val json = Json { ignoreUnknownKeys = true }
    private val engine = RuleEngine()

    private fun resource(path: String): String =
        javaClass.getResourceAsStream(path)?.bufferedReader()?.use { it.readText() }
            ?: error("resource not found: $path")

    private val rulesets: List<Ruleset> by lazy {
        listOf("any").map { RulesetCodec.parse(resource("/rules/bundled/mapquest/$it.json")) }
    }

    private val rules: List<Rule> by lazy { rulesets.flatMap { it.rules } }

    private val bundledRules: LayeredRules by lazy { LayeredRules(bundled = rules) }

    private val fixtures: List<Fixture> by lazy {
        json.decodeFromString(FixtureFile.serializer(), resource("/fixtures/mapquest.json")).fixtures
    }

    @Test
    fun bundledRulesetsListOnlyMapQuest() {
        assertTrue(rules.isNotEmpty())
        assertTrue(rules.all { it.packageNames == listOf("com.mapquest.android.ace") })
        assertTrue("any.json is language-independent", rules.all { it.locales.isEmpty() })
    }

    @Test
    fun everyFixtureExtractsExpectedOutput() {
        assertTrue("expected fixtures to exist", fixtures.isNotEmpty())
        for (fixture in fixtures) {
            val snapshot = NotificationSnapshot(
                packageName = fixture.packageName,
                notificationId = 1,
                title = fixture.snapshot.title,
                text = fixture.snapshot.text,
                iconDrawable = fixture.snapshot.iconDrawable,
            )
            val result = engine.evaluate(snapshot, bundledRules, locale = fixture.locale, nowEpochSeconds = 0)
            val name = fixture.name
            if (!fixture.expected.matched) {
                assertEquals("fixture '$name' must not match any rule (matched ${result.matchedRuleId})", null, result.instruction)
                continue
            }
            assertTrue("fixture '$name' should match a rule", result.matched)
            val instruction = result.instruction!!
            assertEquals("fixture '$name' maneuver", fixture.expected.maneuver, instruction.maneuver.name)
            fixture.expected.ruleId?.let { assertEquals("fixture '$name' matched rule", it, result.matchedRuleId) }
            fixture.expected.distanceMeters?.let { assertEquals("fixture '$name' distance", it, instruction.distanceMeters) }
            fixture.expected.primaryText?.let { assertEquals("fixture '$name' road line", it, instruction.primaryText) }
        }
    }

    /** Every rule is pinned by at least one fixture, so none can silently stop matching. */
    @Test
    fun everyRuleIsCoveredByAFixture() {
        val pinned = fixtures.mapNotNull { it.expected.ruleId }.toSet()
        assertEquals(emptySet<String>(), rules.map { it.id }.toSet() - pinned)
    }

    /**
     * Every turn drawable of MapQuest's action table (APK 10.37.0) has an arrow, on the side its
     * name says: one left out would silently show as UNKNOWN, a swapped one as a wrong turn.
     */
    @Test
    fun everyMapQuestDrawableHasAnArrowOnItsOwnSide() {
        val sides = listOf("left", "right")
        val turns = sides.flatMap { side ->
            listOf("${side}turn", "slight${side}turn", "sharp${side}turn", "${side}fork", "${side}exit", "${side}ramp", "enterhighwayfrom$side", "${side}uturn")
        }
        val roundabouts = sides.flatMap { side ->
            listOf("${side}roundaboutenter", "${side}roundaboutpass") + (1..12).map { "${side}roundaboutexit$it" }
        }
        val others = listOf("depart", "continueon", "middlefork", "arrive")
        for (name in turns) {
            val maneuver = maneuverFor(name)
            assertTrue("$name is $maneuver", maneuver.endsWith(if ("left" in name) "LEFT" else "RIGHT"))
        }
        for (name in roundabouts) assertEquals(name, "ROUNDABOUT", maneuverFor(name))
        assertEquals(listOf("STRAIGHT", "STRAIGHT", "STRAIGHT", "ARRIVE"), others.map(::maneuverFor))
    }

    private fun maneuverFor(iconDrawable: String): String {
        val snapshot = NotificationSnapshot(
            packageName = "com.mapquest.android.ace",
            notificationId = 1,
            title = "300ft",
            text = "Example St",
            iconDrawable = iconDrawable,
        )
        return engine.evaluate(snapshot, bundledRules, locale = "en-US", nowEpochSeconds = 0).instruction!!.maneuver.name
    }
}
