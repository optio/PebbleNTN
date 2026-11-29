# Debug and Maintainer Requirements

## REQ-DEBUG-001 — History detail
Each retained eligible event SHALL show timestamp, package, event type, selected raw fields, active ruleset, match result, normalized output, trace and transport result.

## REQ-DEBUG-002 — No unrelated history
No debug record SHALL be created for a disabled package.

## REQ-DEBUG-003 — Rule creation
A user SHALL be able to start a new rule from a captured event.

## REQ-DEBUG-004 — Re-run
A retained event SHALL be rerunnable against current, bundled, downloaded or selected candidate rules.

## REQ-DEBUG-005 — Export modes
The app SHALL provide rules-only, privacy-safe diagnostic and full diagnostic exports.

## REQ-DEBUG-006 — Explicit sharing
The app SHALL use the Android Sharesheet and SHALL never automatically transmit diagnostics.

## REQ-DEBUG-007 — Privacy explanation
Before diagnostic export, the app SHALL explain that private content is limited to what the navigation app displayed in its notification, while clearly listing examples of private information that notification may contain.

## REQ-DEBUG-008 — Developer workbench
The repository SHALL include a CLI capable of inspecting exported JSON and read-only Room databases, testing candidate rules, generating diffs, sanitizing fixtures and producing regression reports.

## REQ-DEBUG-009 — Community contribution
The maintainer workflow SHALL support GitHub pull requests containing rules, fixtures, expected outputs and generated regression reports.

## REQ-DEBUG-010 — Per-element parse breakdown
The event detail SHALL present the normalized output broken down per watchface element — maneuver, distance, primary text, secondary text and ETA — with a key for each element, shown even when an element is empty. When the maneuver is UNKNOWN, the detail SHALL indicate that the watch renders the fallback glyph. The persisted rule-evaluation trace SHALL be displayed (rule id, layer and outcome per evaluated rule).

## REQ-DEBUG-011 — In-app contribution of unmatched captures
When notifications have been captured that no rule matched (apps without rules yet, or new notification shapes), the app SHALL surface a low-friction way for the user to contribute those diagnostics so support can be added. It SHALL show an indication (e.g. a dashboard prompt) whose visibility is driven by the count of such captures. When the user opens the contribution flow, the app SHALL let them choose what to share: the **full** dataset that retains the raw notification text **including street names**, which is the default because it is more valuable (it lets maintainers add missing translations for direction/turn words in the user's language); or the **privacy-safe redacted** dataset (REQ-DEBUG-005; free text such as road names and destinations removed, only structure — maneuver keywords, digits, units — and package name retained). The full option SHALL be presented with the privacy explanation (REQ-DEBUG-007) so the user understands it includes destinations, road names and route context, and the redacted option SHALL be selectable with a single tap. Before sharing, the app SHALL let the user review the exact dataset for the chosen option. Sharing SHALL open the user's email app with the chosen diagnostics attached and the recipient and subject prefilled where the platform allows; nothing SHALL be transmitted automatically (REQ-DEBUG-006). If the attachment would exceed 10 MB it SHALL be truncated to the newest events that fit. All user-facing strings SHALL be Android resources.

**Acceptance:** Unit test that the capped export keeps only the newest events under the byte cap and reports truncation; unit test that the unmatched-capture count excludes matched events; emulator verification that a captured unmatched notification surfaces the prompt, that the review screen offers full (with street names, preselected) vs redacted and shows the exact chosen dataset, and that the share action opens an email app with the attachment.

## REQ-DEBUG-012 — Versions recorded per event
Each retained debug event SHALL record the PebbleNTN version name and code, the source navigation app's version name and code, and the versions of the bundled rulesets that hold rules for that app, as they were when the event was recorded. Privacy-safe and full exports SHALL carry these versions per event (they are not personal data and are not redacted), and the export metadata SHALL carry PebbleNTN's version name and code at export time. Events recorded before versions were stored SHALL export them as absent. The event detail screen SHALL show them.

## REQ-DEBUG-013 — Repeated notifications grouped
Consecutive debug events of the same card — the same app, channel, template and text with only numbers changed, the same result, icon match and versions — SHALL be stored as one event with an occurrence count, its first and latest times, and its first and latest notification. A different card in between SHALL start a new event. The debug history SHALL show the count and time span; the event detail SHALL show the count, the last-seen time and the latest notification's text fields. Exports SHALL carry the count, first and last seen times and the latest snapshot (redacted like the first in privacy-safe mode), and SHALL include as many events as the retention keeps.

## REQ-DEBUG-014 — Packages in exports
So that maintainers can consider making user-added package names (REQ-ANDROID-023) built in, every export SHALL list in its metadata the package names the user added, per app id, at export time (an empty list when there are none), in every mode: package names are not personal data. Each exported event SHALL carry the package that posted it, the one used to detect the app, and SHALL be flagged `customPackage: true` when that package is user-added at export time; an event from a built-in package carries no flag. These fields came with export schema version 4.

**Acceptance:** Unit tests of the export builder (the flag on an event from a user-added package, none on a built-in one, the metadata list in every mode, an empty list without user-added packages) and of the exporter (both the full and the size-capped exports carry them).

## REQ-DEBUG-015 — Install record in exports
So that a report shows where the running version came from (#119), every export SHALL carry in its metadata an `install` object, in every mode, rules-only included: `installSource` (`play`, `fdroid`, `obtainium`, `manual`, `other` or `unknown`, as classified by REQ-ANDROID-020), `installingPackage`, `initiatingPackage` and `originatingPackage` (the raw package names, or null where Android gives none), `firstInstallTime` and `lastUpdateTime` (ISO 8601 UTC, or null after a failed lookup) and `updatedSinceInstall` (true, false, or null after a failed lookup). The values come from the device's package manager at app start only; nothing is sent. The export schema version is 5.

**Acceptance:** Unit tests of the export builder (the object with every field in each mode, each kind in lower case, the nulls after a failed lookup, schema version 5) and of the exporter (both the full and the size-capped exports carry it).

## REQ-DEBUG-016 — Driving log in exports
So that the When driving timing can be tuned from real trips (#132, REQ-ANDROID-024), the app SHALL keep a driving log in memory, the last 500 entries, one for each speed estimate and each decision: the time, the measured and planned speed in km/h (null when unknown), the driving speed in use in km/h, and the decision (`SAMPLE`, `HIDE`, `SHOW`, `KEPT_OPEN` or `RESET`). The log SHALL hold no notification text, street or place name. The privacy-safe and the full export SHALL carry it as `drivingLog`, oldest first, speeds rounded to one decimal; a rules-only export SHALL NOT. The export schema version is 6.

**Acceptance:** Unit tests of the log (order, the oldest dropping after 500, no text field), of the export builder (the section in the privacy-safe and full exports, numbers, times and decision names only, none in rules-only, schema version 6) and of the exporter (both the full and the size-capped exports carry it).

## REQ-DEBUG-017 — Connection log in exports
So that a drive the app went silent on can be explained (#149), the app SHALL keep a connection log of the last 300 entries, each with a time, an event and, for a replay, a count. The events are:
- `PROCESS_START`: the app process started.
- `LISTENER_CONNECTED` and `LISTENER_DISCONNECTED`.
- `ACTIVE_REPLAYED`: ongoing notifications of enabled apps were read again after a connect, with how many (REQ-ANDROID-012).
- `USER_RECONNECT`: the user tapped Reconnect notification access.

The log SHALL survive a process restart (it is kept in the app's private storage, which is not backed up), SHALL start empty when the stored log is unreadable, and SHALL hold no package name, notification key, notification text, street or place name. The privacy-safe and the full export SHALL carry it as `connectionLog`, oldest first; a rules-only export SHALL NOT. The export schema version is 8.

**Acceptance:** Unit tests of the log (order, time and count, a new process reading what the previous one wrote, the oldest dropping at capacity, an unreadable or failing storage) and of the export builder (the section in the privacy-safe and full exports, times, event names and counts only, none in rules-only, schema version 8).
