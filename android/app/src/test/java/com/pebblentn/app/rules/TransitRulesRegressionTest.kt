package com.pebblentn.app.rules

import com.pebblentn.app.notification.NotificationSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rule regression for the bundled Transit rules (#128; AGENTS.md rule 14: rule changes require
 * fixtures + regression tests).
 *
 * Transit GO's notification is a custom layout: the text extras say only "Transit GO", and the step
 * is in the layout's text views, read into [NotificationSnapshot.customViewTexts] by view id name
 * (route-capture emulator, Transit 6.0.10, London, 2026-11-29: `text` = the line, `main_instruction`
 * = "in 3 minutes"). `any.json` shows any step as it is; `en.json` reads an English wait.
 */
class TransitRulesRegressionTest {

    @Serializable
    private data class FixtureSnapshot(
        val channelId: String? = null,
        val template: String? = null,
        val title: String? = null,
        val customViewTexts: Map<String, String>? = null,
    )

    @Serializable
    private data class Expected(
        val matched: Boolean = true,
        val maneuver: String? = null,
        val ruleId: String? = null,
        val primaryText: String? = null,
        val secondaryText: String? = null,
        val noDistance: Boolean = false,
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
        listOf("any", "en").map { RulesetCodec.parse(resource("/rules/bundled/transit/$it.json")) }
    }

    private val rules: List<Rule> by lazy { rulesets.flatMap { it.rules } }

    private val fixtures: List<Fixture> by lazy {
        json.decodeFromString(FixtureFile.serializer(), resource("/fixtures/transit.json")).fixtures
    }

    @Test
    fun bundledRulesetsListOnlyTransit() {
        assertTrue(rules.isNotEmpty())
        assertTrue(rules.all { it.packageNames == listOf("com.thetransitapp.droid") })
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
                channelId = fixture.snapshot.channelId,
                template = fixture.snapshot.template,
                title = fixture.snapshot.title,
                customViewTexts = fixture.snapshot.customViewTexts,
            )
            val result = engine.evaluate(snapshot, LayeredRules(bundled = rules), locale = fixture.locale, nowEpochSeconds = 0)
            val name = fixture.name
            if (!fixture.expected.matched) {
                assertEquals("fixture '$name' must not match any rule (matched ${result.matchedRuleId})", null, result.instruction)
                continue
            }
            val instruction = result.instruction ?: error("fixture '$name' should match a rule")
            assertEquals("fixture '$name' maneuver", fixture.expected.maneuver, instruction.maneuver.name)
            fixture.expected.ruleId?.let { assertEquals("fixture '$name' matched rule", it, result.matchedRuleId) }
            fixture.expected.primaryText?.let { assertEquals("fixture '$name' road line", it, instruction.primaryText) }
            fixture.expected.secondaryText?.let { assertEquals("fixture '$name' second line", it, instruction.secondaryText) }
            if (fixture.expected.noDistance) assertNull("fixture '$name' has no distance", instruction.distanceMeters)
        }
    }

    /** Every rule is pinned by at least one fixture, so none can silently stop matching. */
    @Test
    fun everyRuleIsCoveredByAFixture() {
        val pinned = fixtures.mapNotNull { it.expected.ruleId }.toSet()
        assertEquals(emptySet<String>(), rules.map { it.id }.toSet() - pinned)
    }

    @Test
    fun theEnglishWaitOutranksTheGenericStep() {
        val byId = rules.associate { it.id to it.priority }
        assertTrue(byId.getValue("transit-go-departure-en") > byId.getValue("transit-go-step"))
    }
}
