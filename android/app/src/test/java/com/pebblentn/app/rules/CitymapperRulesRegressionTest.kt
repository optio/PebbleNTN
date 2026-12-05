package com.pebblentn.app.rules

import com.pebblentn.app.notification.NotificationSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/**
 * Rule regression for the bundled Citymapper rules (#129; AGENTS.md rule 14: rule changes require
 * fixtures + regression tests).
 *
 * Citymapper GO's `trip-progress` notification (route-capture emulator, Citymapper 11.56.1, walking
 * and cycling, London, 2026-11-29) has only `Arrive <time>` in its title, with empty text. The rule
 * shows the trip with that clock as the second line and the ETA, with no arrow. Ride steps wait for
 * a real trip's capture.
 */
class CitymapperRulesRegressionTest {

    @Serializable
    private data class FixtureSnapshot(
        val channelId: String? = null,
        val title: String? = null,
        val text: String? = null,
    )

    @Serializable
    private data class Expected(
        val matched: Boolean = true,
        val maneuver: String? = null,
        val ruleId: String? = null,
        val primaryText: String? = null,
        val secondaryText: String? = null,
        val etaEpochSeconds: Long? = null,
        val noDistance: Boolean = false,
    )

    @Serializable
    private data class Fixture(
        val name: String,
        val locale: String,
        val packageName: String,
        val source: String = "synthetic",
        val nowEpochSeconds: Long = 0,
        val timeZone: String = "UTC",
        val snapshot: FixtureSnapshot,
        val expected: Expected,
    )

    @Serializable
    private data class FixtureFile(val note: String = "", val fixtures: List<Fixture>)

    private val json = Json { ignoreUnknownKeys = true }

    private fun resource(path: String): String =
        javaClass.getResourceAsStream(path)?.bufferedReader()?.use { it.readText() }
            ?: error("resource not found: $path")

    private val rules: List<Rule> by lazy { RulesetCodec.parse(resource("/rules/bundled/citymapper/en.json")).rules }

    private val fixtures: List<Fixture> by lazy {
        json.decodeFromString(FixtureFile.serializer(), resource("/fixtures/citymapper.json")).fixtures
    }

    @Test
    fun bundledRulesetListsOnlyCitymapperInEnglish() {
        assertTrue(rules.isNotEmpty())
        assertTrue(rules.all { it.packageNames == listOf("com.citymapper.app.release") })
        assertTrue(rules.all { it.locales == listOf("en") })
    }

    @Test
    fun everyFixtureExtractsExpectedOutput() {
        assertTrue("expected fixtures to exist", fixtures.isNotEmpty())
        for (fixture in fixtures) {
            val engine = RuleEngine(zone = { ZoneId.of(fixture.timeZone) })
            val snapshot = NotificationSnapshot(
                packageName = fixture.packageName,
                notificationId = 1,
                channelId = fixture.snapshot.channelId,
                title = fixture.snapshot.title,
                text = fixture.snapshot.text,
            )
            val result = engine.evaluate(snapshot, LayeredRules(bundled = rules), locale = fixture.locale, nowEpochSeconds = fixture.nowEpochSeconds)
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
            fixture.expected.etaEpochSeconds?.let { assertEquals("fixture '$name' ETA", it, instruction.etaEpochSeconds) }
            if (fixture.expected.noDistance) assertNull("fixture '$name' has no distance", instruction.distanceMeters)
        }
    }

    /** Every rule is pinned by at least one fixture, so none can silently stop matching. */
    @Test
    fun everyRuleIsCoveredByAFixture() {
        val pinned = fixtures.mapNotNull { it.expected.ruleId }.toSet()
        assertEquals(emptySet<String>(), rules.map { it.id }.toSet() - pinned)
    }
}
