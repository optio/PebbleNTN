package com.pebblentn.app.rules

import com.pebblentn.app.notification.NotificationSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Rule regression for the bundled TomTom GO Navigation rules (#160; AGENTS.md rule 14: rule changes
 * require fixtures + regression tests).
 *
 * TomTom GO's ongoing notification (diagnostics exports, TomTom GO 3.6.326, en-GB): title = only the
 * distance to the next maneuver, text = its road or place. TomTom draws its arrows in code, so the
 * step is UNKNOWN; the idle "TomTom GO Navigation" card between steps stays unmatched.
 */
class TomTomGoRulesRegressionTest {

    @Serializable
    private data class FixtureSnapshot(
        val channelId: String? = null,
        val category: String? = null,
        val title: String? = null,
        val text: String? = null,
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

    private val rules: List<Rule> by lazy { RulesetCodec.parse(resource("/rules/bundled/tomtom-go/any.json")).rules }

    private val fixtures: List<Fixture> by lazy {
        json.decodeFromString(FixtureFile.serializer(), resource("/fixtures/tomtom-go.json")).fixtures
    }

    @Test
    fun bundledRulesetListsOnlyTomTomGoInAnyLanguage() {
        assertTrue(rules.isNotEmpty())
        assertTrue(rules.all { it.packageNames == listOf("com.tomtom.gplay.navapp") })
        assertTrue(rules.all { it.locales.isEmpty() })
    }

    @Test
    fun everyFixtureExtractsExpectedOutput() {
        assertTrue("expected fixtures to exist", fixtures.isNotEmpty())
        for (fixture in fixtures) {
            val snapshot = NotificationSnapshot(
                packageName = fixture.packageName,
                notificationId = 1,
                channelId = fixture.snapshot.channelId,
                category = fixture.snapshot.category,
                title = fixture.snapshot.title,
                text = fixture.snapshot.text,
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
}
