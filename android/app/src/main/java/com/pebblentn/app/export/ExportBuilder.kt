package com.pebblentn.app.export

import com.pebblentn.app.data.DebugEvent
import com.pebblentn.app.data.ConnectionLogEntry
import com.pebblentn.app.data.DrivingLogEntry
import com.pebblentn.app.notification.NotificationSnapshot
import com.pebblentn.app.rules.Rule
import com.pebblentn.app.update.InstallKind
import com.pebblentn.app.update.InstallRecord
import java.time.Instant
import java.util.Locale
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The three export modes (spec/300-data/ExportFormat.md, REQ-DEBUG-005). */
enum class ExportMode {
    /** Selected user rules only; no notification content. Default. */
    RULES_ONLY,

    /** Rules + structurally redacted notification fields + match metadata. */
    PRIVACY_SAFE,

    /** Rules + raw selected notification fields. Requires explicit opt-in + warning + preview. */
    FULL,
}

@Serializable
data class ExportMetadata(
    /**
     * 2 adds [appVersionCode] and the per-event versions (#84); 3 the grouped occurrences (#86); 4
     * [userAddedPackages] and the per-event [ExportedEvent.customPackage]; 5 [install] (#119); 6 the
     * [ExportBundle.drivingLog] (#132); 7 [watchSettings] and [ExportedWatchOutput.compactText] (#134); 8
     * the [ExportBundle.connectionLog] (#149).
     */
    val schemaVersion: Int = SCHEMA_VERSION,
    val mode: String,
    val exportedAt: String,
    /** PebbleNTN's version at export time; each event also carries the version that recorded it. */
    val appVersion: String,
    val appVersionCode: Long? = null,
    val androidRelease: String,
    /**
     * The device UI language tag (e.g. "it-IT"). Google Maps localizes its notifications, so this
     * tells a maintainer which language's rules a shared log can improve (spec/300-data/ExportFormat).
     */
    val locale: String = "und",
    /**
     * The package names the user added, per app id, at export time (FR7), so maintainers can consider
     * making them built in. Package names are not personal data; present in every mode.
     */
    val userAddedPackages: Map<String, List<String>> = emptyMap(),
    /** What installed or last updated this version, and when (REQ-DEBUG-015); present in every mode. */
    val install: ExportInstall = ExportInstall.from(InstallRecord.UNKNOWN),
    /**
     * The watchapp's settings as the phone mirrors them, by setting name (`DIRECTIONS_TEXT`: 0 Full,
     * 1 Compact, #134 FR7.6), so a maintainer sees which road line the watch got. Null before a
     * watchapp ever sent its settings. Setting values are not personal data; present in every mode.
     */
    val watchSettings: Map<String, Int>? = null,
) {
    companion object {
        const val SCHEMA_VERSION = 8
    }
}

/**
 * The install record at export time (REQ-DEBUG-015, #119), from the device's package manager only.
 * [installSource] is the lower-case [InstallKind]; the times are ISO 8601 UTC. Package names and
 * install times are not notification content, so they are in every mode. Nulls are written as
 * `null`: Android gave no value, or the lookup failed.
 */
@Serializable
data class ExportInstall(
    val installSource: String,
    val installingPackage: String?,
    val initiatingPackage: String?,
    val originatingPackage: String?,
    val firstInstallTime: String?,
    val lastUpdateTime: String?,
    val updatedSinceInstall: Boolean?,
) {
    companion object {
        fun from(record: InstallRecord): ExportInstall = ExportInstall(
            installSource = record.kind.name.lowercase(Locale.ROOT),
            installingPackage = record.installingPackage,
            initiatingPackage = record.initiatingPackage,
            originatingPackage = record.originatingPackage,
            firstInstallTime = record.firstInstallTime?.let { Instant.ofEpochMilli(it).toString() },
            lastUpdateTime = record.lastUpdateTime?.let { Instant.ofEpochMilli(it).toString() },
            updatedSinceInstall = record.updatedSinceInstall,
        )
    }
}

/**
 * The versions an event was recorded with (#84): PebbleNTN, the navigation app (its notification
 * texts, layouts and drawables change between releases) and the bundled rulesets that hold rules for
 * it. Version strings are not personal data, so they are kept in privacy-safe exports. Null on events
 * recorded before the app stored them.
 */
@Serializable
data class ExportedVersions(
    val appVersion: String? = null,
    val appVersionCode: Long? = null,
    val sourceAppVersion: String? = null,
    val sourceAppVersionCode: Long? = null,
    val rulesetVersions: List<String> = emptyList(),
)

/**
 * What the watch was shown for an event: the normalized instruction the matched rule produced.
 * Absent when nothing matched — then nothing was sent to the watch.
 */
@Serializable
data class ExportedWatchOutput(
    val maneuver: String,
    val distanceMeters: Int? = null,
    val primaryText: String? = null,
    val secondaryText: String? = null,
    val stopsRemaining: Int? = null,
    /** The compact road line the rule found (#134), sent instead of [primaryText] in Compact mode. */
    val compactText: String? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ExportedEvent(
    /** The package that posted the notification, the one used to detect the app. */
    val packageName: String,
    /**
     * True when [packageName] is one the user added (FR7), as of the export. Omitted for a built-in
     * package, so those events read exactly as before.
     */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val customPackage: Boolean = false,
    val eventType: String,
    val disposition: String,
    val matchedRuleId: String? = null,
    val versions: ExportedVersions = ExportedVersions(),
    /**
     * Consecutive notifications of the same card, grouped into this event (#86): how many, when the
     * first and the latest were posted, and the latest one ([snapshot] is the first). [lastSnapshot]
     * is null when it occurred once.
     */
    val occurrences: Int = 1,
    val firstSeenMillis: Long? = null,
    val lastSeenMillis: Long? = null,
    val watchOutput: ExportedWatchOutput? = null,
    val snapshot: NotificationSnapshot? = null,
    val lastSnapshot: NotificationSnapshot? = null,
)

/**
 * One driving log entry (#132 FR14, REQ-DEBUG-016): when, the measured and planned speed in km/h
 * (one decimal, null when unknown), the driving speed in use and the decision (SAMPLE, HIDE, SHOW,
 * KEPT_OPEN, RESET). Numbers and a decision name only, so the same in every mode that has events.
 */
@Serializable
data class ExportedDrivingEntry(
    val timeMillis: Long,
    val measuredKmh: Double?,
    val plannedKmh: Double?,
    val thresholdKmh: Double,
    val decision: String,
) {
    companion object {
        fun from(entry: DrivingLogEntry): ExportedDrivingEntry = ExportedDrivingEntry(
            timeMillis = entry.timeMillis,
            measuredKmh = entry.measuredKmh?.let(::oneDecimal),
            plannedKmh = entry.plannedKmh?.let(::oneDecimal),
            thresholdKmh = oneDecimal(entry.thresholdKmh),
            decision = entry.decision.name,
        )

        private fun oneDecimal(value: Double): Double = Math.round(value * 10) / 10.0
    }
}

/**
 * One connection log entry (#149, REQ-DEBUG-017): when, the event (PROCESS_START,
 * LISTENER_CONNECTED, LISTENER_DISCONNECTED, ACTIVE_REPLAYED, USER_RECONNECT) and, for a replay, how
 * many ongoing notifications of enabled apps were read again. No text, so the same in every mode that
 * has events.
 */
@Serializable
data class ExportedConnectionEntry(
    val timeMillis: Long,
    val event: String,
    val count: Int? = null,
) {
    companion object {
        fun from(entry: ConnectionLogEntry) = ExportedConnectionEntry(entry.timeMillis, entry.event.name, entry.count)
    }
}

@Serializable
data class ExportBundle(
    val metadata: ExportMetadata,
    val userRules: List<Rule> = emptyList(),
    val events: List<ExportedEvent> = emptyList(),
    /** The When driving log, oldest first (#132 FR14.2): in the privacy-safe and full exports. */
    val drivingLog: List<ExportedDrivingEntry> = emptyList(),
    /** Listener connects/disconnects and process starts, oldest first (#149): privacy-safe and full. */
    val connectionLog: List<ExportedConnectionEntry> = emptyList(),
)

/**
 * Builds the JSON payload for a diagnostic/rule export. Pure and deterministic; the caller handles
 * user consent, preview and sharing (nothing is transmitted here). Privacy-safe redacts notification
 * text; full includes raw selected fields; rules-only includes no notification content at all.
 */
class ExportBuilder(
    private val redactor: Redactor = Redactor(),
    private val json: Json = Json { prettyPrint = true; prettyPrintIndent = "  "; encodeDefaults = true },
) {
    fun build(
        mode: ExportMode,
        userRules: List<Rule>,
        events: List<DebugEvent>,
        appVersion: String,
        androidRelease: String,
        exportedAt: String,
        locale: String = "und",
        appVersionCode: Long? = null,
        /** The user-added package names per app id (FR7). */
        userAddedPackages: Map<String, List<String>> = emptyMap(),
        /** What installed or last updated this version (REQ-DEBUG-015). */
        installRecord: InstallRecord = InstallRecord.UNKNOWN,
        /** The When driving log (#132 FR14); left out of a rules-only export. */
        drivingLog: List<DrivingLogEntry> = emptyList(),
        /** The connection log (#149); left out of a rules-only export. */
        connectionLog: List<ConnectionLogEntry> = emptyList(),
        /** The mirrored watch settings by name (#134 FR7.6), or null before any arrived. */
        watchSettings: Map<String, Int>? = null,
    ): String {
        val metadata = ExportMetadata(
            watchSettings = watchSettings,
            mode = mode.name,
            exportedAt = exportedAt,
            appVersion = appVersion,
            appVersionCode = appVersionCode,
            androidRelease = androidRelease,
            locale = locale,
            userAddedPackages = userAddedPackages,
            install = ExportInstall.from(installRecord),
        )
        val custom = userAddedPackages.values.flatten().toSet()
        // The log holds no text (FR14.1), so it needs no redaction and is the same in both modes.
        val driving = drivingLog.map(ExportedDrivingEntry::from)
        val connections = connectionLog.map(ExportedConnectionEntry::from)
        val bundle = when (mode) {
            ExportMode.RULES_ONLY -> ExportBundle(metadata, userRules = userRules)
            ExportMode.PRIVACY_SAFE ->
                ExportBundle(metadata, userRules, events.map { toExported(it, redact = true, custom) }, driving, connections)
            ExportMode.FULL ->
                ExportBundle(metadata, userRules, events.map { toExported(it, redact = false, custom) }, driving, connections)
        }
        return json.encodeToString(ExportBundle.serializer(), bundle)
    }

    private fun toExported(event: DebugEvent, redact: Boolean, customPackages: Set<String>): ExportedEvent {
        val snapshot = event.snapshot?.let { if (redact) redactor.redact(it) else it }
        val lastSnapshot = event.lastSnapshot?.let { if (redact) redactor.redact(it) else it }
        // The maneuver and distance are already normalized (no free text), so they survive
        // redaction; the road text came from the notification and must not.
        val watchOutput = event.instruction?.let {
            ExportedWatchOutput(
                maneuver = it.maneuver.name,
                distanceMeters = it.distanceMeters,
                primaryText = it.primaryText?.let { text -> if (redact) redactor.redactText(text) else text },
                secondaryText = it.secondaryText?.let { text -> if (redact) redactor.redactText(text) else text },
                stopsRemaining = it.stopsRemaining,
                compactText = it.compactText?.let { text -> if (redact) redactor.redactText(text) else text },
            )
        }
        return ExportedEvent(
            packageName = event.packageName,
            customPackage = event.packageName in customPackages,
            eventType = event.eventType.name,
            disposition = event.disposition,
            matchedRuleId = event.matchedRuleId,
            versions = event.versions.let {
                ExportedVersions(
                    appVersion = it.appVersionName,
                    appVersionCode = it.appVersionCode,
                    sourceAppVersion = it.sourceAppVersionName,
                    sourceAppVersionCode = it.sourceAppVersionCode,
                    rulesetVersions = it.rulesetVersions?.split(',')?.filter(String::isNotBlank).orEmpty(),
                )
            },
            occurrences = event.occurrences,
            firstSeenMillis = event.eventTimestampMillis,
            lastSeenMillis = event.lastEventTimestampMillis ?: event.eventTimestampMillis,
            watchOutput = watchOutput,
            snapshot = snapshot,
            lastSnapshot = lastSnapshot,
        )
    }
}
