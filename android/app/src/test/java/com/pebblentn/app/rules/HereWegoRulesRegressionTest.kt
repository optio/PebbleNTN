package com.pebblentn.app.rules

import com.pebblentn.app.notification.NotificationSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rule regression for the bundled HERE WeGo rules (#146; AGENTS.md rule 14: rule changes require
 * fixtures + regression tests).
 *
 * HERE WeGo's guidance card (a US beta tester's export, HERE WeGo 4.22): title = the road of the
 * next maneuver, text = only the distance. The turn is only in the large icon, so road steps and
 * exits take their arrow from `iconDrawable`, matched against HERE WeGo 4.22's `notification_*`
 * drawables (names read from the APK with `aapt2 dump resources`), UNKNOWN without a match. `any.json` holds the language-independent road step, `en.json` the English titles
 * ("Follow the route", a compass heading, "Exit <n> / <town>").
 */
class HereWegoRulesRegressionTest {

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
        val compactText: String? = null,
        val noCompactText: Boolean = false,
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
        listOf("any", "en").map { RulesetCodec.parse(resource("/rules/bundled/here-wego/$it.json")) }
    }

    private val rules: List<Rule> by lazy { rulesets.flatMap { it.rules } }

    private val bundledRules: LayeredRules by lazy { LayeredRules(bundled = rules) }

    private val fixtures: List<Fixture> by lazy {
        json.decodeFromString(FixtureFile.serializer(), resource("/fixtures/here-wego.json")).fixtures
    }

    @Test
    fun bundledRulesetsListOnlyHereWego() {
        assertTrue(rules.isNotEmpty())
        assertTrue(rules.all { it.packageNames == listOf("com.here.app.maps") })
        assertTrue("any.json is language-independent", rulesets[0].rules.all { it.locales.isEmpty() })
        assertTrue("en.json is English only", rulesets[1].rules.all { it.locales == listOf("en") })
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
            fixture.expected.compactText?.let { assertEquals("fixture '$name' compact road line", it, instruction.compactText) }
            if (fixture.expected.noCompactText) {
                assertNull("fixture '$name' must have no compact road line", instruction.compactText)
            }
        }
    }

    /** Every rule is pinned by at least one fixture, so none can silently stop matching. */
    @Test
    fun everyRuleIsCoveredByAFixture() {
        val pinned = fixtures.mapNotNull { it.expected.ruleId }.toSet()
        assertEquals(emptySet<String>(), rules.map { it.id }.toSet() - pinned)
    }

    /** The English titles outrank the generic road step, which would read them as a road. */
    @Test
    fun englishTitlesOutrankTheRoadStep() {
        val byId = rules.associate { it.id to it.priority }
        val road = byId.getValue("here-wego-road-step")
        for (id in listOf("here-wego-follow-route-en", "here-wego-heading-en", "here-wego-exit-en")) {
            assertTrue("$id above the road step", byId.getValue(id) > road)
        }
        assertEquals(rules.size, rules.map { it.priority }.toSet().size)
    }
}
