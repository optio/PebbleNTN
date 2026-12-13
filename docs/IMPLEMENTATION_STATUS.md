# Implementation Status

_Last updated: 2026-12-13_

## Rerouting state on the watch (2026-12-13, #125)

**Milestone:** post-M12 feature (protocol 1.6, phone app, rules and watchapp). Branch
`feat/rerouting-125`.

**Requirements being implemented.** REQ-WATCH-028 (new):
- Maneuver code 13 `REROUTING`, a forked-road glyph in every pack and size, no distance, the app's own
  message as the road line. Never vibrates; the same instruction after it doesn't buzz again (phone:
  `ReducerState.lastSentManeuver`; watch: `instruction_change.c`, which replaces the text copy with a
  hash).
- Google Maps: `google-maps-rerouting` and `-no-title` in `any.json`, all languages in one pattern.
  en, de, fr, es, it, ja and zh-TW are the string `DA_REROUTING` of Maps 26.14; most are also in old
  route-capture runs. Spanish "Redirigiendo..." was unknown until now.
- OsmAnd: new `osmand/any.json`. A title with a distance but no turn (`0 m • `) is OsmAnd's off-route
  state: its source gives only that turn type an empty name. It was taken for an at-the-maneuver card.
- Vela Maps "Rerouting…" (from its source) and HERE WeGo's `notification_reroute` icon.
- Organic Maps posts no such card (its source), and CoMaps is its fork, so neither has a rule.

**Commands executed.** `scripts/generate-protocol.sh`; `watchapp/tools/gen_maneuver_bitmaps.py`;
`aapt2 dump resources` on the capture emulator's Google Maps; `pebble build` and emulator screenshots on
all five platforms; `scripts/test-all.sh`. The saved route-capture runs replayed with the new rules:
130 distinct rerouting cards recognised, none missed. aplite free heap at load 3483 bytes (was
3431): the watch now keeps only the glyph on screen loaded instead of every one it has drawn.

**Known blockers.** None. Not confirmed by a capture or the app's own strings: Google Maps in Dutch,
Portuguese, Polish and Simplified Chinese, Vela Maps, and the HERE WeGo card. Where the wording differs,
the watch keeps the last arrow, as before. Not tried on a real watch.

**Next atomic task.** Review and merge the pull request.

## Offer Google Play when an update is available (2026-12-13, #165)

**Milestone:** post-M12 feature (phone app only; no protocol or watchapp change). Branch
`feat/offer-google-play-165`.

**Requirements being implemented.** REQ-ANDROID-026 (new), amending REQ-ANDROID-020 and -022:
- "Update from GitHub / F-Droid / Obtainium" first asks "Update from Google Play instead?": settings,
  own rules and history are kept, it is optional, and Play can be a day or two behind.
- Open Google Play / Continue with {source} / Don't ask about Google Play again (kept for good).
- Only where Google's own Play Store handles `market://` links, so not on phones without it, with it
  disabled, or with microG's stand-in (same package name). Needs `com.android.vending` in `<queries>`.
- Google Play is listed last under Other sources on those phones, also after declining.

**Commands executed.** New unit and Compose tests; `scripts/test-all.sh`; a debug build on a temporary
Android 17 Google Play emulator: each button opened the right app, the question survived a theme
change, "Don't ask again" survived a restart, and with the Play Store disabled Google Play was not
mentioned.

**Known blockers.** "Settings are kept" relies on Google Play signing with the release key
(docs/PLAY_CONSOLE.md, section 1). Confirm in Play Console that the app signing certificate's SHA-256
is the release key's, 75:EF:A3:EA:…:41:A7:B4:6B, or update a GitHub install from Play once, before
merging.

**Next atomic task.** Merge after that check.

## MapQuest: turn arrow, distance and road (2026-12-12, #159)

**Milestone:** post-M12 rules addition (no engine, protocol or watchapp change). Branch
`feat/mapquest-159`.

**Requirements being implemented.** #159, from emulator trips with MapQuest 10.34.0 in Austin (en-US)
and Paris (fr-FR), and the resources and action table of APK 10.37.0:
- MapQuest posts one ongoing notification (channel `NavigationNotificationChannel`). Title = only the
  distance to the next maneuver, without a space (`300ft`, `0.2mi`), text = its road. The turn is
  only in the large icon, one of MapQuest's own drawables. No ETA.
- `rules/bundled/mapquest/any.json`, rule `mapquest-road-step`, any language: arrow from
  `iconDrawable` (48 drawables), distance from the title, road from the text. The "Starting
  navigation…" card stays unmatched: it carries the arrival icon but no distance.
- New catalog app `mapquest`, marked as having official rules; package added to the manifest
  `<queries>`, which the icon matcher needs to read its drawables. README line added.
- Fixtures (`rules/fixtures/mapquest.json`) and `MapQuestRulesRegressionTest`; text-fit,
  setup-progress, app-packages, catalog and workbench lists updated.
- Route-capture harness: MapQuest driver, `scenarios/mapquest-first.json`, tests and README section.

**Commands executed.** apkeep 1.1.0 + `apksigner verify --print-certs` + `aapt2 dump` on MapQuest;
`routecap.py install mapquest`, manual trips and `routecap.py run scenarios/mapquest-first.json` on
`PebbleNTN_Capture_API_34`; a PebbleNTN debug build on the same emulator; `scripts/test-all.sh`.

**Verified on the emulator.** PebbleNTN recorded 52 card groups over five trips: 47 matched
with the arrow MapQuest showed, 5 were the start card. Icon distances were 2.1 to 3.0, with the next
maneuver at 27 or more (accepted below 24). Seen live: depart, left and right turn, left U-turn, left
ramp, entering a highway from the right, right exit, roundabout entry and fifth exit, arrival.

**Known blockers.** None. Not seen live, only mapped from the APK: kilometres and metres, forks, left
exits, slight and sharp turns, right U-turns, and other roundabout exits. Walking, cycling and transit
trips weren't tried.

**Next atomic task.** A real drive with MapQuest on the next release.
## R8 optimization: Play recommendation (2026-12-10, #162)

**Milestone:** post-M12 build hardening (no app behaviour change). Branch `build/r8-optimization`.

**Requirements being implemented.** #162, Play's "Improve your app's memory and performance with
R8 optimization":
- R8 was already on (minify, resource shrinking, `proguard-android-optimize.txt`, full mode, no
  broad keep rules). The bundle's `r8.json`, which Play reads for its DEX code optimization
  metrics: 4.18% not optimized, 3.41% not shrunk, 3.33% not obfuscated (Play's minimum: 25%;
  it alerts only above 10 MB of DEX, ours is 3.2 MB).
- The one gap: optimized resource shrinking was off. `android.r8.optimizedResourceShrinking=true`
  in `gradle.properties` (opt-in on AGP 8.12/8.13, default from AGP 9). Release APK 3,962,469 →
  3,937,369 bytes, bundle resources 303,523 → 260,360 bytes; stats unchanged or slightly better.
- `scripts/check_r8_stats.py` reads `r8.json` from a release bundle and fails when optimization,
  shrinking, obfuscation or optimized resource shrinking is off, in ProGuard compatibility mode,
  or above 10% not optimized / shrunk / obfuscated (stricter than Play, to catch a broad library
  keep rule early). Run by `android.yml` (release bundle per PR) and before every Play upload
  (`play-release.yml`); unit tests in `scripts/test_check_r8_stats.py`, run by `test-all.sh`.

**Commands executed.** `:app:bundleRelease` / `:app:assembleRelease` before and after; `unzip -p`
on `r8.json`; merged R8 configuration (`mapping/release/configuration.txt`) checked for broad keep
rules; the release APK (debug-signed) launched on `pebblentn-api34`: onboarding and dashboard
render, no crash or missing resource; `scripts/test-all.sh`.

**Known blockers.** Play's recommendation may be generic: if it stays after the next upload, read
its details in Play Console (Android vitals → DEX code optimization).

**Next atomic task.** Upload the next release to Play and check the recommendation. Separately, a
baseline/startup profile (needs a macrobenchmark module and a device).
## TomTom GO Navigation: distance and road (2026-12-09, #160)

**Milestone:** post-M12 rules addition (app only; no engine, protocol or watchapp change). Branch
`feat/tomtom-go-160`.

**Requirements being implemented.** #160, from two diagnostics exports (TomTom GO 3.6.326, en-GB):
- TomTom posts one ongoing notification (category `navigation`). Title = only the distance to the
  next maneuver, text = its road or place. Between steps it posts an idle `TomTom GO Navigation`
  card with no text. No ETA, progress or custom layout.
- `rules/bundled/tomtom-go/any.json`, rule `tomtom-go-road-step`, any language: title is a bare
  distance (Latin unit symbols) and text exists. Output: UNKNOWN arrow, distance from the title,
  road from the text. The idle card stays unmatched, so the watch keeps the last step.
- No arrow: the APK has no turn-arrow drawables (`aapt2 dump resources`); TomTom draws its arrows
  in code, so drawable-reference matching (#74, #156) cannot apply.
- The catalog marks TomTom GO as having official rules. README line added.
- Fixtures (`rules/fixtures/tomtom-go.json`, placeholder names): yards, miles, zero, a town, metric
  German, a decimal comma, and guards (idle card, distance without road, a title with more than a
  distance). New `TomTomGoRulesRegressionTest`; text-fit, setup-progress, app-packages and
  workbench lists updated.

**Commands executed.** apkeep 1.1.0 (APKPure, sha256 checked against the GitHub release digest) +
`aapt2 dump resources` on TomTom GO 3.6.326; `scripts/test-all.sh`.

**Known blockers.** None. TomTom's notification icon is still unknown (large icon? small bitmap?):
the icon is only read for apps whose rules map icons.

**Next atomic task.** A drive with TomTom GO on the next release, to confirm the steps on the
watch, and an icon diagnostic for apps without icon references (#160 follow-up).

## Edge-to-edge insets and the Play listing text (2026-12-06, #153, #124)

**Milestone:** post-M12 Play readiness (app UI and store metadata; no protocol, rule or watchapp
change). Branch `fix/edge-to-edge-153`.

**Requirements being implemented.**
- #153, Play Console warnings for 0.0.88: "edge-to-edge may not display for all users" and "uses
  deprecated APIs or parameters for edge-to-edge".
  - `MainActivity` already called `enableEdgeToEdge()`. All 13 Scaffolds applied their padding,
    but nothing handled the keyboard or a landscape display cutout. With edge-to-edge, Android
    doesn't resize the window for the keyboard. Every Scaffold now sets
    `contentWindowInsets = WindowInsets.safeDrawing` (system bars, cutout, keyboard).
    `EdgeToEdgeInsetsTest` fails for any Scaffold without it.
  - Deprecated APIs: in the R8 release dex, every reference to `Window.setStatusBarColor`,
    `setNavigationBarColor`, `set*ContrastEnforced` and the deprecated cutout modes was inside
    `androidx.activity`'s own `EdgeToEdgeApi26/28/29/30` classes (via `enableEdgeToEdge()`).
    `activity` 1.13.0 still has them. Maintainer's decision: **no edge-to-edge on Android 12 to
    14.**
    - `MainActivity` no longer calls `enableEdgeToEdge()`. Android 15+ is edge-to-edge anyway
      (enforced at targetSdk 35+). `ui/SystemBars` only sets the bar icons' light or dark
      appearance through `WindowInsetsControllerCompat`; on 12 to 14 it sets the status bar icons
      only.
    - On Android 12 to 14 the system draws opaque bars. The theme is now day/night
      (`values`, `values-night`): `colorPrimaryDark` and `windowBackground` take the system's
      dynamic neutral background (`system_neutral1_10` / `_900`), so the status bar matches the
      screens. The navigation bar stays the theme's black. No deprecated bar attribute is used.
    - R8 now drops `EdgeToEdge*`. The release dex has no `setStatusBarColor`,
      `setNavigationBarColor` or `set*ContrastEnforced` left. Remaining: Compose UI's own dialog
      window (`DialogWrapper`) calls `setDecorFitsSystemWindows`, and `Api28Impl` sets cutout mode
      `ALWAYS` (3, not deprecated). Every `AlertDialog` uses these.
    - `EdgeToEdgeInsetsTest` also checks that the activity never calls `enableEdgeToEdge()`, that
      only API 35+ draws edge-to-edge, and that no theme sets a deprecated bar attribute.
  - The newer Compose lint (`NonObservableLocale`) found `languageLabel` reading
    `Locale.getDefault()` in a composable. It now uses the configuration's locale, so language
    names follow a language change.
- #124: `full_description.txt` now matches the Play Console text (plain hyphens, no per-app notes,
  a recognised-apps list). HERE WeGo moves to the supported list (arrows since #156). Transit and
  Citymapper are listed as recognised until their ride steps work (#128, #129). 2,246 characters.

**Library versions.**
- `androidx.activity:activity-compose` 1.9.3 → **1.13.0**: the newest stable. Its AAR metadata
  needs compileSdk 36 and AGP 8.9.1, both met.
- Compose BOM 2024.12.01 → **2026.06.01** (ui 1.11.4, material3 1.4.0): the newest BOM within the
  baseline. Every BOM from 2026.08.00 ships ui 1.12+ / material3 1.5, whose AAR metadata needs
  compileSdk 37 and AGP 9.1. That would be a baseline change (compileSdk, AGP 9, Gradle), not
  part of this issue.

**Commands executed.** Google Maven metadata and AAR metadata for both libraries; `javap` on
`activity` 1.9.3 / 1.13.0 `EdgeToEdge*`; `:app:assembleRelease` + `dexdump` + the R8 mapping;
`scripts/test-all.sh`.

**Known blockers.** Only Play Console can confirm the warnings are gone, after the next upload. If it
still names `setDecorFitsSystemWindows` from `androidx.compose.ui.window.DialogWrapper`, that is
Compose's dialog code, used by every `AlertDialog`, and can't be removed from the app.

**Next atomic task.** Upload the next release to Play and read the pre-launch report and the
edge-to-edge warnings.

## HERE WeGo arrows from the small icon (2026-12-05, #156)

**Milestone:** post-M12 fix to the icon recognizer (app only; no rule, engine, protocol or watchapp
change). Branch `fix/here-small-icon-156`.

**Requirements being implemented.** #156, from the US beta tester's export of Dec 4 (app 0.0.88,
HERE WeGo 4.22.100). It is the first real drive since #146. Every HERE WeGo navigation card matched
and showed road and distance, but went to the watch as `UNKNOWN`. Every snapshot said
`no match: no large icon`.
- Cause, read statically from the HERE WeGo 4.22.110 APK (signer HERE Global BV, `dexdump`):
  `NavigationManagerHandler.sendGuidanceTBTNotification` sets
  `setSmallIcon(DirectionInfo.getCarIcon())`, where the id is `"notification_" +
  snake_case(actionName)`, looked up by name. It never calls `setLargeIcon`. Those names are the
  ones `here-wego/any.json` maps.
- `RuleDrivenLargeIconRecognizer` keeps the large icon first. When the large icon is missing or
  does not match, it tries the small icon:
  - a resource icon by its name (`SmallIconNames`): a drawable of the posting package or its
    family root, exact, image not loaded;
  - any other small icon by pixels, like a large icon.
  The diagnostic says which, e.g. `notification_left_turn 0.0 (small icon, by name)`, or
  `no large icon; small icon <name> is not a turn`. `IconMatch.Matched.source` is new.
- REQ-SEC-003 and `PRIVACY_REVIEW.md` extend the icon exception to the small icon (name only for a
  resource of the navigation app). The HERE WeGo rule comment is corrected.
- Tests: `SmallIconNamesTest` (by name, logo, other package, mipmap, family root, bundled HERE
  names) and `RuleDrivenLargeIconRecognizerTest` (real notifications under Robolectric, with
  native graphics: small icon by name, large icon still wins, no icon rule means no icon read).

**Library versions.** No new library.

**Commands executed.** Diagnostics analysis (Python); `apkeep` 1.1.0 (APKPure, static analysis
only), `apksigner verify`, `aapt2 dump badging`, `dexdump`; targeted unit tests; validate-spec-assets,
validate-rules; `scripts/test-all.sh`.

**Known blockers.** No device test: the HERE WeGo APK is arm64-only and there is no x86_64
emulator run for it. A real drive is the production test.

**Next atomic task.** After release, a HERE WeGo drive. The export should show
`notification_* 0.0 (small icon, by name)` and arrows on the watch.

## Transit GO from its custom notification layout (2026-11-29, #128)

**Milestone:** post-M12 notification reading and rules (app only). Branch
`feat/transit-custom-view-128`, stacked on `feat/citymapper-rules-129`.

**Requirements being implemented.** #128, from the route-capture emulator run:
- Transit GO's notification is a custom layout (`DecoratedCustomViewStyle`): its text extras say
  only "Transit GO", and the step is in the layout's text views (the line `NOR` in `text`, "in 3
  minutes" in `main_instruction`).
- New `RemoteViewsTextReader` (behind `CustomViewTextReader`). For an allowlisted package with a
  custom layout, it applies the collapsed RemoteViews off-screen on the listener's main thread,
  falling back to the expanded ones when the collapsed layout has no text. It keeps only visible
  text views' texts, keyed by id name, at most 24 of 200 characters (`CustomViewTexts`). A failure
  means no texts, logged; the notification is still processed.
- `NotificationSnapshot.customViewTexts`; `customViewText` joins them, and `combinedText` includes
  them last. Rule fields `customView.<name>` and `customViewText` (`SnapshotFields.isKnown`, also
  used by the validator). Debug detail shows them. Debug grouping counts them only when present, so
  every other event keeps its key. The privacy-safe export redacts the texts like the title.
- REQ-SEC-003 gains the second narrow exception (custom-layout texts only). Updated:
  `PRIVACY_REVIEW.md`, Android.md, Database.md, ExportFormat.md, and RulesJSON.md (a new
  "Rule fields" section).
- Transit rules, `minimumAppVersionCode` 89:
  - `any.json` `transit-go-step`: any step, the instruction on the road line and the line below,
    no arrow.
  - `en.json` `transit-go-departure-en`: "in N minutes" / "now", TRANSIT, the line on the road line
    and the wait below.
- Six fixtures, `TransitRulesRegressionTest`, the workbench (custom-view fields and the
  regression) and `FixtureTextFitTest`. The catalog marks Transit as supported. README updated.

**Library versions.** No new library.

**Commands executed.** Targeted unit tests (`CustomViewTextsTest` including a real RemoteViews
apply under Robolectric, `TransitRulesRegressionTest`, `RuleValidatorTest`,
`DebugEventGroupingTest`, `RedactorTest`); `workbench.py regression`; `scripts/validate-rules.sh`;
`scripts/test-all.sh`.

**Known blockers.** Only the waiting step has been seen. Walking legs, riding, transfers and arrival
need a real GO trip's debug capture (the debug detail now shows the layout's texts by name).

**Next atomic task.** Merge #152 and the two stacked branches together; then capture a real trip with
each app.

## Citymapper GO arrival time (2026-11-29, #129)

**Milestone:** post-M12 rules addition (app only). Branch `feat/citymapper-rules-129`, stacked on
`feat/transit-citymapper-128-129` (#152).

**Requirements being implemented.** #129, the first rules, from the route-capture emulator run:
- In walking and cycling GO, Citymapper's `trip-progress` notification has only `Arrive <time>` in
  its title (empty text, an "End Trip" action).
- `rules/bundled/citymapper/en.json`, rule `citymapper-go-arrival-en`: channel `trip-progress` and
  a bare arrival clock in the title. Output: no arrow (UNKNOWN), "Citymapper GO" on the road line,
  the title on the second line, and the ETA from `arrivalClock`. `minimumAppVersionCode` 89.
- The catalog marks Citymapper as having official rules. README line added.
- Fixtures (`rules/fixtures/citymapper.json`): the captured 12-hour card, a 24-hour one, another
  channel and a non-clock title (neither matches). `CitymapperRulesRegressionTest`, the workbench
  regression and `FixtureTextFitTest` cover them; the text-fit test now passes `channelId`.

**Library versions.** No new library.

**Commands executed.** `workbench.py test` on the Citymapper fixtures; `scripts/test-all.sh`.

**Known blockers.** Ride steps (boarding, stops left, the get-off alert on its own channel) need a
real trip's debug capture.

**Next atomic task.** Transit's custom-view text (#128), stacked on this branch.

## Transit and Citymapper recognised, ready for captures (2026-11-29, #128, #129)

**Milestone:** post-M12 catalog addition (app only; no rules, protocol or watchapp change).
Branch `feat/transit-citymapper-128-129`.

**Requirements being implemented.** Phase 1 of #128 and #129, as both issues ask: start as
recognised (`hasOfficialRules: false`, `captureAvailable: true`) and switch to official rules once
real captures validate them.
- Catalog entries `transit` (`com.thetransitapp.droid`) and `citymapper`
  (`com.citymapper.app.release`).
- Both packages added to the manifest `<queries>`, and locked in `NavigationAppCatalogTest`. The
  Play catalog keeps 30 packages, not counting the fixture publisher.
- Users can enable either app, and record a debug capture during a GO trip for the rules.

**Why no rules yet.** Public APKs read with `aapt2` (Transit 6.3.7, signed by The Transit App and
Google Play; Citymapper 11.57.2, signed by Citymapper Ltd.) don't show how the ongoing notification
is laid out. Its text is built in code, much of it from trip data. Clues for later:
- Transit ships turn drawables `arrow_turn_{left,right,slight_*,sharp_*,u_turn_*}`, which a
  `maneuverMap` could use if they turn out to be the notification's small icon.
- Citymapper has the channels `channel_name_go_trip_progress` and `channel_name_go_get_off_alerts`,
  so GO progress and the get-off alert are probably separate notifications.

**Route capture (emulator, London, 2026-11-29).** The harness now installs Play-only apps from a
local x86_64 `.xapk` (`install <app> --bundle`), and opens each app's trip list by deep link.
Picking a trip and GO is still manual. A manual GO run showed:
- Transit's notification is a custom view. Its text extras say only "Transit GO", and the step
  ("NOR", "in 3 minutes") is in the RemoteViews.
- Citymapper's walking and cycling GO notification carries only "Arrive <time>".

Neither has text the current rule engine can turn into turns. The details are in
`tools/route-capture/README.md`.

**Library versions.** No new library.

**Commands executed.** `./gradlew :app:testDebugUnitTest`; `scripts/test-all.sh`; the route-capture
unit tests; manual GO runs on `PebbleNTN_Capture_API_37` (Windows emulator).

**Known blockers.** Transit needs custom-view text reading, which is a new app capability.
Citymapper's ride steps (boarding, get-off alert) need a real trip.

**Next atomic task.** Get a debug capture of a guided trip (walking leg, boarding, riding with
stops left, transfer, arrival) for each app, then write `rules/bundled/{transit,citymapper}/`.

## Google Maps going silent mid-drive: listener recovery and connection log (2026-11-29, #149)

**Milestone:** post-M12 Android reliability fix (app only; no rules, protocol or watchapp change).
Branch `fix/listener-149`, stacked on `feat/here-wego-146` (#148), so #145, #146 and #149 can be
merged to main together.

**Requirements being implemented.** #149. The reporter's diagnostics exports (S23+, Android 17,
One UI 9, Google Maps 26.46/26.47) show the navigation notification stops reaching the app part-way
through drives since mid-November. Every card that did arrive matched, so the rules are not at
fault. The cause (listener disconnected, process killed, or nothing delivered) can't be told from an
export today.
- REQ-ANDROID-012 automatic recovery:
  - `onListenerDisconnected` requests a rebind.
  - `onListenerConnected` replays the ongoing posted notifications through the privacy gate, oldest
    first (`ActiveNotificationReplay`). Before, a running navigation waited for the next update, even
    though the refresher's KDoc already promised a replay.
- A removal ends the session only for the notification that last gave an instruction (by key, in
  memory only). With no such notification known, or no key, it ends as before. Before, any removal
  of a Google Maps notification (a traffic alert, say) sent Navigation stopped to the watch.
- REQ-DEBUG-017: `ConnectionLogRepository`, the last 300 events, kept in private shared preferences
  so it survives the process being killed. Events: `PROCESS_START`, `LISTENER_CONNECTED`,
  `LISTENER_DISCONNECTED`, `ACTIVE_REPLAYED` (count) and `USER_RECONNECT`. Exported as
  `connectionLog` in the privacy-safe and full modes; export schema 8.
- The replay waits for the allowlist cache (`EnabledAppRepository.awaitCacheLoaded`). An emulator
  test caught it: after the system restarted a killed process, it connected the listener before the
  cache was built, and the replay saw every package as disabled.
- The dashboard already shows the last eligible notification time, so no new UI.

**Verified on the emulator** (`pebblentn-api34`, debug build plus fixture publisher), with the
connection log read from the app's private storage:
- Granting access logged `PROCESS_START`, `LISTENER_CONNECTED` and `ACTIVE_REPLAYED`.
- Revoking and re-granting access logged `LISTENER_DISCONNECTED`, then `LISTENER_CONNECTED` and a
  replay of the ongoing fixture (count 1).
- A `kill -9` of the app process: the system restarted it, and the log shows `PROCESS_START`,
  `LISTENER_CONNECTED` and a replay with count 1.

**Library versions.** No new library.

**Commands executed.** Targeted unit tests (`ConnectionLogRepositoryTest`,
`ActiveNotificationReplayTest`, `DebugCaptureProcessorTest`, `NotificationDispatcherTest`,
`ExportBuilderTest`, `DiagnosticExporterTest`, `EnabledAppRepositoryTest`);
`scripts/validate-spec-assets.sh`; `scripts/test-all.sh`; the emulator checks above.

**Known blockers.** The root cause isn't proven; the next failing drive's export, with the
connection log, will show it.

**Next atomic task.** Merge #148 and this branch; then a drive on the reporting phone and an export.

## HERE WeGo support (2026-11-29, #146)

**Milestone:** post-M12 new navigation app, bundled rules and catalog only (no engine, protocol or
watchapp change). Branch `feat/here-wego-146`, which includes `fix/comaps-shields-145` (#147);
merged to main as one PR (#148). A real drive is the production test; problems found there go to a
new issue.

**Requirements being implemented.** #146, from the same US beta tester's export (HERE WeGo 4.22,
279 events, none shown on the watch). HERE WeGo's guidance card: title = the road of the next
maneuver, text = only the distance; the turn is only in the large icon.
- `rules/bundled/here-wego/any.json`: `here-wego-road-step` (100), road and distance in any
  language, arrow from `iconDrawable`: 49 `notification_*` drawables of HERE WeGo 4.22.100 (turns,
  bear, forks, exits, ramps, U-turns, roundabout exits 1-12 both directions, arrive; reroute and
  ferry as UNKNOWN so they are never misread as a turn). Names read with `aapt2 dump resources`
  from the APK (APKPure via EFF's `apkeep`, signer HERE Global BV checked); the resource files are
  obfuscated but the names survive, which is all `getIdentifier` needs.
- `en.json`: `here-wego-follow-route-en` (150, STRAIGHT), `here-wego-heading-en` (145, a compass
  heading at the start, STRAIGHT), `here-wego-exit-en` (140, `Exit <n> / <town>`, compact text the
  town, arrow from the icon).
- Catalog `here-wego` → `hasOfficialRules: true` (the catalog test ties it to the bundled rules);
  README line. 26 fixtures (14 for the icon map) (placeholders, guards for the service, empty and Android Auto cards),
  `HereWegoRulesRegressionTest`, workbench regression and `FixtureTextFitTest` cover HERE WeGo.
- Replaying the export: all 97 navigation cards match, none of the service, empty or Android Auto
  cards.

**Library versions.** No new library.

**Commands executed.** `python3 tools/rule-workbench/workbench.py regression` (HERE WeGo 26/26);
`scripts/validate-rules.sh`; `scripts/test-all.sh`.

**Known blockers.** The icon match is unverified on a device: the APK is arm64-only, so it doesn't
run on the x86_64 emulator, and the tester's export has no icon data (no rules then).

**Next atomic task.** After release, a real drive with HERE WeGo (without Android Auto); a new
issue for anything it finds.

## CoMaps / Organic Maps compact road line on US roads (2026-11-29, #145)

**Milestone:** post-M12 rules fix, bundled rules only (no engine, protocol or watchapp change).
Branch `fix/comaps-shields-145`; it is released by the release workflow on merge.

**Requirements being implemented.** #145, from a US beta tester's diagnostics export (CoMaps,
en-US, Android 17, app 0.0.81 to 0.0.86). On US roads CoMaps' text carries route shields and
signposts (`[54] <road>`, `[<ref>] [<ref> West] : <road>`, `<exit> : [<ref>] > <town>; <town>`),
31 of the 74 matched cards. REQ-RULE-018 assumed the two apps give the street alone.
- `compactText` in `comaps-navigation-step` and `organic-maps-navigation-step`: one `regexCapture`
  on `text` that drops an exit number, the bracketed shields and a `:` before the road, or keeps
  only the destinations after `>`. A plain street stays the same. Full (`primaryText`) is unchanged.
- Ruleset versions `comaps-2026.11.29` and `organic-maps-2026.11.29`; `minimumAppVersionCode` 83
  (the release that understands `compactText`, as REQ-RULE-019 asks).
- 9 fixtures per app, with placeholder roads and towns; the CoMaps and Organic Maps Kotlin
  regression tests now check `expected.compactText`. REQ-RULE-018 updated.
- The same export's HERE WeGo cards (no rules, capture-only) went to #146: the turn is only in the
  large icon and HERE WeGo's drawable names are not known yet.

**Library versions.** No new library.

**Commands executed.** `python3 tools/rule-workbench/workbench.py regression` (CoMaps 30/30,
Organic Maps 21/21); `scripts/validate-rules.sh`; `scripts/test-all.sh`.

**Known blockers.** None.

**Next atomic task.** Merged together with #146 in #148.

## Google Maps rule fixes from diagnostics (2026-11-21, #143)

**Milestone:** post-M12 rules fix, bundled rules only (no engine, protocol or watchapp change).
Branch `fix/gm-rules-143`; it is released by the release workflow on merge.

**Requirements being implemented.** #143, found by replaying two full diagnostics exports (Google
Maps en-US, Android 17, about 770 distinct cards) through the bundled rules with the workbench.
- Lane rules accept "Use the 2nd from the right/left lane" (the four `use-lane` rules). The
  interchange card no longer falls through to `destination-approach` as ARRIVE.
- `destination-approach-en` excludes steps starting with "At".
- Exit rules accept a road number before "exit" ("Take the N9 exit"; the four `take-exit` rules).
  "Take the 2nd exit" is not caught.
- New `google-maps-walk-to-stop-en` (196): the stop is the main text, the arrival time comes from
  subText.
- New `google-maps-drive-overview-en` (195) and `google-maps-enter-exit-via-en` (56).
- New `google-maps-icon-fallback` in `any.json` (32): a titled card no text rule understands, with a
  recognised turn icon, takes the icon's arrow. Destination icons are excluded. The table is a subset
  of `icon-step`'s, so the device's icon candidates don't change.
- Ruleset versions `google-maps-en-2026.11.21` and `google-maps-any-2026.11.21`. 17 fixtures with
  placeholder names (capture and synthetic, including guards). Replaying the real exports changes
  exactly the 19 affected cards and nothing else.

**Library versions.** No new library.

**Commands executed.** `python3 tools/rule-workbench/workbench.py regression` (Google Maps 223/223);
`scripts/validate-rules.sh` (OK); `scripts/validate-spec-assets.sh` (OK); `scripts/test-all.sh`.

**Known blockers.** None.

**Next atomic task.** Merge and release; check a motorway interchange and a transit walk on a real
phone.

## Early warning Off by default (2026-11-21, #141)

**Milestone:** post-M12 fix, watchapp and phone, with no protocol change. Branch
`fix/early-warning-off-default`; it is released by the release workflow on merge.

**Requirements being implemented.** #141, as REQ-WATCH-022 (Distance: Off is the default).
- Watchapp `kDefaults[SET_WARN_DISTANCE]` is `EARLY_WARN_OFF` (it was 25 m since #102). Repeat,
  pattern and strength keep their defaults. This matches `early_warning.h` and
  `spec/400-ui/WatchUI.md`, which already said Off. The #139 follow-up about WatchUI.md is resolved by
  this change.
- Phone `WatchSetting.EARLY_WARN_DISTANCE` default is 0, so the mirror agrees with the watch. The
  early warning explanation now names Off as the default, with 25 m / 80 ft as an example.
- Existing installs keep their saved distance; only fresh installs and settings resets start at Off.

**Library versions.** No new library.

**Commands executed.** `scripts/test-watchapp-unit.sh` (settings_sync green); scoped Gradle run of
`ui.watchsettings.*` and `core.*` (green); `scripts/validate-spec-assets.sh` (OK);
`StoreScreenshotsTest` with `PEBBLENTN_STORE_SCREENSHOTS_DIR` (no image changed); `scripts/test-all.sh`.

**Known blockers.** None.

**Next atomic task.** Merge, release, and upload the new `watchapp.pbw` to the Pebble appstore, so
fresh watch installs get the Off default.

## Watch settings help text (2026-11-20, #139)

**Milestone:** post-M12 enhancement, phone only (no protocol or watchapp change). Branch
`feat/watch-settings-help`; it is released by the release workflow on merge.

**Requirements being implemented.** #139 FR1–FR7, NFR1–NFR5 (record
`aidlc/spaces/default/intents/261120-watch-settings-help/`), as REQ-ANDROID-021 (Help paragraph and
acceptance), with REQ-ANDROID-024, REQ-ANDROID-025 and `AndroidUI.md` amended.
- Every Watch settings row shows a short help line under its value (`WatchSettingsUi.help`). Every
  value list starts with a fuller explanation (`WatchSettingsUi.details`, with the early warning in
  the watch's units). The 15 shortcut actions carry descriptions (`watch_values_shortcut_descriptions`).
- The Directions note is now the Directions text row's help. The When driving paragraph stays, and
  its switch and speed get help lines. Wording checked against `watchapp/src/c/` (table in the
  record's `code-summary.md`).
- 54 new strings and 1 array. `watch_directions_text_explanation` is removed.

**Library versions.** No new library.

**Commands executed.** Baseline of the two Watch settings test classes (12 + 14, green); scoped
Gradle runs per layer (16 + 25, green); full `:app:testDebugUnitTest` (768 tests, 0 failures, 4
skipped); `:app:lintDebug` (0 errors, no warning in a changed file); `scripts/validate-spec-assets.sh`
(OK, 34 files); `StoreScreenshotsTest` with `PEBBLENTN_STORE_SCREENSHOTS_DIR` (2-watch-settings and
3-accent-colour changed); `tools/play_store_graphics.py` and `--check` with the pebble tool's Python,
because the system `python3` has no Pillow (OK).

**Known blockers.** None. `spec/400-ui/WatchUI.md` still says the early warning is Off by default,
while the watchapp's default is 25 m since #102. Left for a follow-up.

**Next atomic task.** Build and Test: `scripts/test-all.sh`, the release APK size delta (< 50 KB), and
a look at the screen on a phone with TalkBack and at 200 % font size.

## OsmAnd street and arrival time, Directions text, Play debug symbols (2026-11-10, #134, #136)

**Milestone:** post-M12 enhancement, protocol 1.5. To be released by the release workflow on merge;
versionCode/versionName are not changed here (rule packs that need it declare 83, the next code).

**Requirements being implemented.** #134 FR1–FR4, FR6, FR7, NFR1–NFR7 (record
`aidlc/spaces/default/intents/261110-osmand-bigtext/`), as REQ-RULE-018 (compact road line),
REQ-RULE-019 (arrival clock), REQ-WATCH-027 and REQ-ANDROID-025 (Directions text), with
REQ-RULE-017, REQ-WATCH-025, REQ-ANDROID-021, `RuleEngine.md`, `RulesJSON.md`, `Protocol.md` (1.5;
1.4 was not recorded there), `Pebble.md`, `WatchUI.md`, `AndroidUI.md` and `ExportFormat.md`
(schema 7) amended. FR5 (emulator runs) belongs to Build and Test.
- Rule format: output `compactText`; extractor `arrivalClock` (`ArrivalClock.kt`: 24 h, 12 h, 上午/下午;
  next occurrence in the phone's zone with a minute of grace, whole minutes); `RuleEngine` takes a
  zone provider; `DrivingSpeedEstimator` reuses the parser; the validator checks the new extractor;
  the leading-distance strip knows the Chinese units. Python workbench in lockstep (fixture
  `nowEpochSeconds` / `timeZone`, `noCompactText` / `noSecondaryText` / `noEta`).
- OsmAnd, 9 languages: `-street` rules one step above each maneuver rule read bigText's first line
  (OsmAnd's own `route_*` strings, recorded in the intent's `osmand-strings.md`); full road line =
  that line without the next step's distance, compact = the street (roundabout: from the exit number
  on). Every rule takes the second line and the ETA from the summary line's arrival clock (German no
  longer sends the remaining distance; its `-street` rules now give the full line, the street as
  compact). Google Maps: generator emits `compactText` and the arrival-clock ETA; en/zh/any edited by
  hand; Vela Maps likewise. Organic Maps and CoMaps unchanged.
- Directions text (key 44, persist key 32, setting count 27): phone `WatchSetting.DIRECTIONS_TEXT`,
  `ProtocolCodec.encodeState(compact)`, controller re-send on change, a pre-1.5 watchapp keeps the
  phone's value, Watch settings "Directions" group, export `metadata.watchSettings` and
  `watchOutput.compactText`; watch: table entry, in-place row "Directions text" on every platform,
  About line (not on aplite).
- #136: release `ndk { debugSymbolLevel = "SYMBOL_TABLE" }`.

**Library versions.** No new library.

**Commands executed.** Baseline `scripts/test-all.sh` on `2afb066` (green; 703 JVM tests per variant,
4 skipped; workbench 189/21/12/195/60; 13 watch host tests). `scripts/generate-protocol.sh` (and
`--check`); `python3 tools/rule-workbench/gen_localized_google_maps.py`; scoped Gradle runs per layer;
`python3 tools/rule-workbench/workbench.py regression` (google-maps 206/206, comaps 21/21,
organic-maps 12/12, osmand 243/243, vela-maps 63/63); `scripts/test-watchapp-unit.sh` (13 programs,
OK); `scripts/build-watchapp.sh` (all five platforms; aplite free heap at load 3431 B: 3482 B before,
REQ-WATCH-025 floor 3416 B); `./gradlew :app:assembleRelease :app:bundleRelease` before and after the
#136 change (APK byte-identical, sha256 `ae1591a0…`); `scripts/validate-spec-assets.sh` (OK, 34
files); `scripts/validate-rules.sh`; final `scripts/test-all.sh` (green; 753 JVM tests per variant, 0
failures, 4 skipped; lint 0 errors).

**Known blockers.**
- #136 / FR6.1: the bundle gets no `BUNDLE-METADATA/com.android.tools.build.debugsymbols/`. The app's
  only native libraries (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`) come
  stripped from their AARs, so AGP reports "Unable to extract native debug metadata … already been
  stripped" (and no NDK is installed locally). The setting is kept and does no harm (FR6.2 met), but
  Play's warning cannot be cleared from this repository.
- OsmAnd layouts other than the Dutch and German captures are read from OsmAnd's source, not seen on
  a device yet: FR5 (en, fr emulator runs) in Build and Test.

**Next atomic task.** Build and Test: run OsmAnd on the Windows emulator in English and French with
`tools/route-capture` (FR5), check the watch row on basalt and aplite, and measure the aplite heap
with Settings open.

## When driving: hide the watchapp while driving (2026-11-08, #132)

**Milestone:** post-M12 enhancement, protocol 1.4. To be released by the release workflow on merge;
versionCode/versionName are not changed here.

**Requirements being implemented.** #132 FR1–FR14, NFR1–NFR6 (record
`aidlc/spaces/default/intents/261108-hide-when-driving/`), as REQ-WATCH-026, REQ-ANDROID-024 and
REQ-DEBUG-016, with REQ-WATCH-005/006/007/025, REQ-ANDROID-021, `spec/200-architecture/Pebble.md`
(launch policy) and `spec/300-data/ExportFormat.md` (schema 6) amended.
- Three synced watch settings (keys 41–43, protocol 1.3 → 1.4): When driving (Show / Hide), the
  metric driving speed (10–60 km/h, default 25) and the imperial one (5–40 mph, default 15), stored as
  list indices at persist keys 29–31 (27 and 28 were taken); `WatchSetting.isShortcut` limited to the
  seven slots.
- Phone: `DrivingSpeedEstimator` (measured speed from Google Maps' `progressMax − progress` over the
  last 60 s, planned speed from the arrival clock), `DrivingPolicy` (hide after 30 s above, 10 s with a
  planned speed above 40 km/h; show after 2 minutes below the speed minus 5 km/h / 3 mph; at most one
  hide and one show per 2 minutes; auto-launch off never reopens; a manual open keeps it for the
  session), `NavigationController` acting on it (`WatchTransport.closeApp` = PebbleKit stop, no state
  sends while hidden, a 10 s timer while hidden, the launch path to show), `DrivingLogRepository` and
  the export's `drivingLog` (schema 6), the When driving section of Watch settings (only for a 1.4
  watchapp), and the dashboard's "Watch: hidden while driving (about 48 km/h)".
- Watch: the When driving row and door with the speed list (`driving_label.c`, host-tested), the About
  line. On aplite the door is not compiled (heap): the row switches Show / Hide in place.

**Library versions.** No new library.

**Commands executed.** `scripts/generate-protocol.sh` (and `--check`), `protocol/check_consistency.py`;
runner check `./gradlew :app:testDebugUnitTest --tests 'com.pebblentn.app.core.DistanceQuantizerTest'`
and `scripts/test-watchapp-unit.sh` (12 host tests, then 13 with `test_driving_label`); scoped Gradle
runs per layer; `./android/gradlew -p android test lint assembleDebug` (debug and release unit tests
699 each, 0 failures, 4 skipped; lint 0 errors, no new warnings; debug APK built);
`scripts/build-watchapp.sh` (all five platforms; aplite free heap at load 3482 B, was 3615 B at HEAD
measured in a temporary worktree, removed afterwards; basalt 42430 B, was 43689 B);
`scripts/validate-spec-assets.sh` (OK, 34 files), `scripts/version.sh --check`,
`scripts/validate-rules.sh`; `scripts/test-all.sh`.

**Known blockers.** No Android emulator in WSL: the end-to-end check of hiding (a real or Windows
emulator drive with Google Maps) and the emulator checks of the watch menu (basalt) and the aplite
row happen at Build and Test. `progressMax − progress` as the remaining route distance in metres is
an assumption from the emulator runs; the timing constants are starting values to tune with the
driving log.

**Next atomic task.** Build and Test: install the watchapp on the basalt and aplite emulators and check
the When driving row, door and list; then a real drive (or route-capture replay) with When driving at
Hide, checking the close, the reopen and the exported `drivingLog`.

## Vela Maps support (2026-10-30, #120)

**Milestone:** post-M12 enhancement. To be released as v0.0.81 by the release workflow on merge;
versionCode/versionName are not changed here.

**Requirements being implemented.**
- FR1: a `vela-maps` catalog entry (`app.vela`, website, `playListed: false`, official rules,
  capture available, on by default) and `app.vela` in the manifest `<queries>`; 28 packages.
- FR2: on a Google Play install Vela Maps is hidden everywhere in the UI but still matched,
  enabled and allowlisted; MicroG Maps' Play behaviour is unchanged.
- FR3: English rules `rules/bundled/vela-maps/en.json` from the rules proposed by the #120
  reporter, with the gaps fixed (bare-instruction titles, exits, roundabouts, U-turn direction,
  "bear", arrival, distinct priorities), synthetic fixtures and `VelaMapsRulesRegressionTest`.
- FR4: a Vela Maps driver and plan in `tools/route-capture`, plus a new US imperial route with an
  en-US scenario.
- FR5: README, counts, `MANIFEST.sha256.json`.

**What changed.**
- `vela-maps` in `rules/catalog/navigation-apps.json`, `app.vela` in the manifest `<queries>`.
- `NavigationAppCatalog.forGooglePlay()` keeps an unlisted entry without `rulesFrom` as an entry of
  its own (no website) and records it in the transient `hiddenAppIds`; `visibleApps` /
  `isVisible` give what the user sees. The UI reads them: `supportedNotInstalled`,
  `EnabledAppRepository.observeEnablement` (Navigation apps rows and dashboard counts), the
  Packages screen, and the Rules screen's official groups (`groupOfficialRules`). Matching,
  enablement, discovery and the allowlist keep using every entry. MicroG Maps still joins Google
  Maps. REQ-ANDROID-023, `spec/200-architecture/Android.md` and the catalog schema describe it.
- `rules/bundled/vela-maps/en.json` (29 rules, `vela-maps-en-2026.10.30`): the issue's rules with
  bare-instruction titles (`vela-bare-*`), approaching arrival, exits left/right above the
  roundabout rule, roundabouts in OSRM/Valhalla/GraphHopper wording above the turns, right and
  left U-turns, "bear", maneuver words read at the start of the instruction, and one priority per
  rule. `rules/fixtures/vela-maps.json` (50 synthetic fixtures); `vela-maps` in the workbench
  regression; a Vela section in `rules/fixtures/README.md`.
- Route capture: a `VelaMaps` driver (newest stable GitHub release through a new
  `ReleaseAsset(stable_only=True)`, `google.navigation:` then `geo:`), "Get started" as a
  first-run label, the `austin-downtown` route (car, bike and foot tracks fetched with
  `fetch-routes`), the `vela-maps-m1` plan (seven European routes in en-GB, Austin in en-US), and
  the README rows.
- README lists Vela Maps. The fastlane full description does not: it is the shared Google Play
  listing, which must not name an app hidden on Play (REQ-ANDROID-023).
- Tests: `VelaMapsRulesRegressionTest` (8), `VelaMapsEnablementTest` (4),
  `VelaMapsNavigationAppsTest` (2), `OfficialRuleGroupsTest` (3), `NavigationAppCatalogTest` (+2,
  three updated), `SetupProgressTest` and `test_validate_catalog.py` updated (28 packages), and 10
  new route-capture harness tests.

**Library versions.** No new library.

**Commands executed.** Baseline: `android/gradlew -p android :app:testDebugUnitTest --tests
'com.pebblentn.app.catalog.*' --tests 'com.pebblentn.app.rules.*' --tests 'com.pebblentn.app.ui.*'`
(252 tests, 0 failures, 4 skipped), `scripts/validate-rules.sh` (OK), route-capture tests (27 OK),
`test_validate_catalog.py` (10 OK). After: the same packages plus `com.pebblentn.app.data.*` (355
tests, 0 failures, 4 skipped); `scripts/validate-rules.sh` (OK; 28 catalog packages; vela-maps 29
rules); `python3 tools/rule-workbench/workbench.py regression` (vela-maps 50/50, the others
unchanged); `python3 -m unittest discover -s tools/route-capture/tests` (37 OK);
`./routecap.py fetch-routes` (austin-downtown car 3403 m, bike 3157 m, foot 3093 m);
`scripts/validate-spec-assets.sh` (OK, 34 files); `scripts/test-all.sh` (exit 0; debug and release
unit tests 630 each, 0 failures, 4 skipped; lint 0 errors, no new warnings);
`android/gradlew -p android :app:assembleDebug`.

**Known blockers.** No Android emulator in WSL: the route-capture run for Vela happens on the
Windows emulator at Build and Test. All Vela fixtures are synthetic.

**Next atomic task.** Build and Test: `./routecap.py install vela-maps`, then
`./routecap.py run scenarios/vela-maps-m1.json --only 'london|austin'` on the Windows emulator.

## Install/update source and a second MicroG Maps package (2026-10-30, #119, #113)

**Milestone:** post-M12 enhancement. Released as v0.0.80 by the release workflow on merge;
versionCode/versionName are not changed here.

**Requirements being implemented.**
- FR1: a once-per-start install record (`update/InstallRecord.kt`): the installing, initiating and
  originating packages, the first-install and last-update times, and a classification (play,
  fdroid, obtainium, manual, other, unknown). The existing `InstallSource` (update destinations,
  REQ-ANDROID-020) is unchanged.
- FR2: a "Phone app version" row at the top of the Updates section for every source ("0.0.80,
  installed by F-Droid", "updated manually", the raw package for another installer, only the version
  after a failed lookup); "Check for updates now" shows a hint instead of "Version …".
- FR3: an `install` object in the metadata of every export mode; export schema 5.
- FR4: `org.ungoogled.android.apps.maps.microg` as a second built-in MicroG Maps package (catalog
  and manifest `<queries>`).
- FR5: REQ-ANDROID-020, REQ-ANDROID-023, the new REQ-DEBUG-015, `spec/300-data/ExportFormat.md`,
  the privacy docs, and `MANIFEST.sha256.json`.

**What changed.**
- New `update/InstallRecord.kt`: `InstallKind`, `InstallRecord` (with `updatedSinceInstall`) and
  `InstallRecords.classify` / `from` / `detectWith` / `detect`. `AppContainer.installRecord` is read
  once per start; `installSource` is untouched.
- New pure `phoneAppVersionText` (`ui/dashboard/PhoneAppVersionRow.kt`). `DashboardScreen` takes an
  `installRecord` and starts the Updates section with the row for every source; the check row's
  summary is "Compare with the latest GitHub release". Strings `dashboard_app_version_installed_by`,
  `_updated_by`, `_installed_manually`, `_updated_manually`, `dashboard_check_update_hint`;
  `dashboard_app_version_play` and `dashboard_version` removed.
- `ExportMetadata.install: ExportInstall` (schema 5); `DiagnosticExporter(installRecord = …)` in both
  `build` and `buildCapped`.
- `microg-maps` lists `org.ungoogled.android.apps.maps.microg`; manifest `<queries>` declares it.
- Tests: `InstallRecordTest` (7), `PhoneAppVersionRowTest` (5), `DashboardUpdatesScreenTest` (+2,
  two updated), `ExportBuilderTest` (+3), `DiagnosticExporterTest` (+2), catalog, families,
  enablement and validator tests updated for the 27th package.

**Library versions.** No new library.

**Commands executed.** `android/gradlew -p android :app:testDebugUnitTest --tests
'com.pebblentn.app.update.*' --tests 'com.pebblentn.app.export.*' --tests
'com.pebblentn.app.ui.dashboard.*' --tests 'com.pebblentn.app.catalog.*'` (baseline 146 tests, 0
failures); `android/gradlew -p android :app:testDebugUnitTest` (611 tests, 0 failures, 4 skipped);
`scripts/validate-rules.sh` (OK; manifest covers 27 catalog packages); `scripts/validate-spec-assets.sh`
(OK, 34 files); `scripts/test-all.sh` (exit 0; debug and release unit tests 611 each, 0 failures, 4
skipped; lint without new issues); `android/gradlew -p android :app:assembleDebug`.

**Known blockers.** No Android emulator in WSL: JVM and Robolectric tests only. What the F-Droid
privileged extension and some stores report as installer is unverified on a device.

**Next atomic task.** Build and Test, then the v0.0.80 release on merge.

## MicroG Maps turn arrows on icon-only cards (2026-10-28, #113 follow-up)

**Milestone:** post-M12 fix of the large-icon recognition (#74) for rule families (#113). Shipped as
v0.0.79 by the release workflow on merge; versionCode/versionName are not changed here (78 / 0.0.78).

**Requirements being implemented.**
- FR1: the rule families record each `rulesFrom` package's root package (the first package of the
  app whose rules it uses), outside Play and in the `forGooglePlay()` view, whatever the catalog
  order. `familyOf` / `applies` are unchanged.
- FR2: `AppIconReferences` looks a drawable up under the posting package first, then under that
  root package name, in the posting app's own context only; the first hit wins and the cache key is
  unchanged. Other apps (CoMaps, Organic Maps, OsmAnd variants, unknown packages) get no retry.
- FR3: released as v0.0.79 through the normal release workflow.

**What changed.**
- `RuleFamilies` records a root package per `rulesFrom` package and exposes
  `resourceFallbackFor(pkg)` (null for every other package, the root included); `of(groups, roots)`
  rejects a root outside the package's family. `ruleFamilies()` takes the root from the `rulesFrom`
  target's first package; `forGooglePlay()` records each joined package's root (the entry's first
  package) in the catalog's `@Transient joinedRoots`, so the Play view keeps it although it has no
  `rulesFrom` left.
- New pure `resourcePackagesToTry(posting, families)` (`notification/icon/IconResourcePackages.kt`).
  `AppIconReferences(context, families, identifiers)` tries each name under those packages in the
  posting app's context, through an injectable `DrawableIdentifiers` lookup (default
  `Resources.getIdentifier`); the cache key is unchanged. `AppContainer` gives it the same families.
- Tests: four in `NavigationAppCatalogTest`, `IconResourcePackagesTest` (5),
  `AppIconReferencesTest` (Robolectric, 5).

**Library versions.** No new library.

**Commands executed.** `android/gradlew -p android :app:testDebugUnitTest --tests
'com.pebblentn.app.catalog.*' --tests 'com.pebblentn.app.notification.*'` (baseline 63 tests, 0
failures; after the change 77, 0 failures); `scripts/test-all.sh` (exit 0; debug and release unit
tests 551 each, 0 failures, 4 skipped; lint without new issues); `android/gradlew -p android
:app:assembleDebug`.

**Known blockers.** No Android emulator (no KVM in WSL) and no phone with MicroG Maps: JVM and
Robolectric tests only. Whether the patched app kept `com.google.android.apps.maps` as its resource
package name can only be seen on a device (debug history "no match: no references" means the lookup
still missed).

**Next atomic task.** Build and Test, then the v0.0.79 release on merge.

### Revision 1 — user-added package names (2026-10-28, FR4–FR7)

**Requirements being implemented.** REQ-ANDROID-023 amended ("User-added package names") and the
new REQ-DEBUG-014 ("Packages in exports"); `spec/300-data/ExportFormat.md` gains "User-added
packages (schema 4)"; `MANIFEST.sha256.json` resynced.
- FR4: a "Packages" link next to "View its rules" for every app with rules, installed or under "Also
  supported" (accessibility label "Package names for <app>"); on Google Play only listed apps, so
  never MicroG Maps.
- FR5: the Packages screen: built-in names locked, user-added ones removable, an add field with inline
  refusal messages (format; a name used by any app, built in or user-added). Stored in private
  SharedPreferences (`pebblentn_custom_packages`), so they survive restarts and updates.
- FR6: the effective catalog (`catalog/EffectiveCatalog.kt`): the bundled catalog with each app's
  user-added packages after its own, then the Play view. It feeds the rule families (a live
  `RuleFamilies.live` view; `RuleFamilies` is now an interface), enablement/allowlist, discovery, the
  install receiver and the debug labels; a change re-renders the icon references and re-runs
  discovery, no restart. A user-added package counts its app as installed and gets the icon fallback
  under the app's first built-in package. No `QUERY_ALL_PACKAGES`.
- FR7: export schema 4: `metadata.userAddedPackages` per app id, and `customPackage: true` on events
  from a user-added package (no field for built-in ones), as of export time.

**Library versions.** No new library.

**Commands executed.** `android/gradlew -p android :app:testDebugUnitTest --tests …` per layer (the
validator and repository, the effective catalog, the UI, the export); `scripts/validate-spec-assets.sh`;
`scripts/test-all.sh`; `android/gradlew -p android :app:assembleDebug`. One incremental compile after
`RuleFamilies` became an interface left stale Compose stability bytecode (`NoSuchFieldError
RuleFamilies.$stable` in `RulePreviewService`), which the Gradle build cache then restored after a
clean; `--no-build-cache` with `:app:clean` fixed it. A fresh checkout (CI) is not affected.

**Known blockers.** No emulator or phone with a renamed MicroG build: JVM and Robolectric only.

**Next atomic task.** Build and Test, then the v0.0.79 release on merge.

### Revision 2 — case-sensitive package names (2026-10-28)

Android package names are case-sensitive, so a user-added name is now only trimmed and stored
exactly as typed (`com.baidu.BaiduMap` keeps its capitals and matches); the duplicate check across
every built-in and user-added package stays case-insensitive (`com.baidu.baidumap` is then refused).
The format accepts capitals. REQ-ANDROID-023 reworded, `MANIFEST.sha256.json` resynced. The Google
Play hiding of MicroG Maps is unchanged (policy risk). Commands: the catalog/UI test packages,
`scripts/validate-spec-assets.sh`, `scripts/test-all.sh`.

## MicroG Maps as a Google Maps variant (2026-10-27, #113)

**Milestone:** post-M12 enhancement of the navigation-app catalog and rule selection (REQ-RULE-015
and the catalog / Navigation apps requirements amended). Not released: versionCode/versionName stay
77 / 0.0.77.

**Requirements being implemented.**
- Rule families: a catalog entry may reuse another entry's rules (`rulesFrom`), and a rule applies to
  every package of its family, for bundled and user rules alike. No rule file and no rule package
  list changes.
- A `microg-maps` catalog entry (MicroG Maps, `app.morphe.android.apps.maps`) using the Google Maps
  rules, with a `website` link to the patch project instead of Google Play.
- Its own Navigation apps row and switch on GitHub, F-Droid and Obtainium installs; on Google Play
  installs (`playListed: false`) it is never listed or linked, and its notifications follow the Google
  Maps switch with the Google Maps rules.
- Manifest `<queries>` (26 navigation packages), catalog schema, Kotlin parser and
  `scripts/validate_catalog.py` checks, package-variant fixtures, README item (the shared fastlane
  description stays unchanged).

**What changed.**
- Catalog: optional `rulesFrom`, `website`, `playListed` (schema, `NavigationAppEntry`, parse checks:
  `rulesFrom` names another app with its own rules and no `rulesFrom`, not itself; `website` is
  https). `NavigationAppCatalog.ruleFamilies()` and the pure `RuleFamilies` resolver;
  `forGooglePlay()` drops unlisted entries and appends their packages to their `rulesFrom` entry, and
  clears every website. `AppContainer` uses that view on `InstallSource.PLAY`, so enablement, the
  lists, the install receiver and the debug labels all follow it.
- Matching: `RuleEngine(families)` (`appliesTo`), `IconCandidates.forPackage`, `rulesetVersionsFor`,
  the override analysis and the rule preview use the family. The icon references are still read
  from the posting package.
- Navigation apps: an app with `rulesFrom` shows and opens the rules it uses; an uninstalled app with
  a `website` opens it ("Open the … website" accessibility action) instead of Google Play.
- `scripts/validate_catalog.py` checks the families (+ `scripts/test_validate_catalog.py`, run by
  `test-all.sh`); the rule workbench mirrors the families; four
  `package-variant-app.morphe.android.apps.maps-*` fixtures. No rule file changed.
- REQ-RULE-015 amended, REQ-ANDROID-023 added, `spec/200-architecture/Android.md` and README updated,
  `MANIFEST.sha256.json` resynced. The fastlane description is unchanged.

**Library versions.** No new library.

**Commands executed.** `android/gradlew -p android :app:testDebugUnitTest` (baseline: 504 tests,
0 failures, 4 skipped; then scoped catalog/rules/notification/data/ui runs; final 537 tests, 0
failures, 4 skipped); `scripts/validate-rules.sh`; `python3 -m unittest` on
`scripts/test_validate_catalog.py` (10 tests); `tools/rule-workbench/workbench.py regression`
(google-maps 195/195); `scripts/validate-spec-assets.sh`; `scripts/test-all.sh` (exit 0; debug and
release unit tests 537 each, lint clean); `:app:assembleDebug`.

**Known blockers.** No Android emulator (no KVM in WSL) and no phone connected: JVM and Robolectric
tests only. Whether the icon-only card's turn arrows resolve under the renamed package
(`getIdentifier` in `app.morphe.android.apps.maps`) can only be seen on a device with MicroG Maps;
without a match the card shows distance, road and ETA with the fallback arrow.

**Next atomic task.** Build and Test: review, then a device check with MicroG Maps if one is at hand.

## Prepare the first Google Play release (2026-10-26, #114)

**Milestone:** post-M12 release readiness for a new distribution channel (new REQ-ANDROID-022;
REQ-ANDROID-013/018/020, REQ-WATCH-017/020 and `spec/600-security-release/SecurityPrivacy.md`
amended). Not released: versionCode/versionName stay 77 / 0.0.77, and the commits carry `[skip ci]`.

**Requirements being implemented.**
- Target SDK 36 with a Play target-SDK gate that fails `play-release.yml` and runs in `release.yml`
  before the build.
- Google Play as an install source (`com.android.vending` → PLAY), detected at runtime: no GitHub
  update check, link or stored GitHub update data on Play installs; the watchapp-newer notice opens
  the Play listing; a Play variant of the onboarding disclosure. Other sources behave as in v0.0.77.
- Accurate privacy policy, Data safety answers, privacy review and listing text (no online rule
  updates claimed).
- `tools/play_store_graphics.py`: Play-sized phone screenshots, watch-screenshot composites and the
  feature graphic, with a `--check` run by `scripts/test-all.sh` when Pillow is available.
- A separate Play upload key (`PLAY_UPLOAD_*` secrets) in `play-release.yml`.
- One install page (README "Distribution") with the watch QR pointing to it, still QR version 3.
- `docs/PLAY_CONSOLE.md` with every Play Console answer and step.

**What changed.**
- `targetSdk` and `playMinTargetSdk` 36. `verifyReleaseTargetSdk` passes at 36 and, with a
  temporary local `targetSdk = 35` (reverted), fails with "targetSdk 35 is below the Play submission
  floor 36". `play-release.yml` runs it without `|| echo`; `release.yml` runs it in the verify job,
  which the release job needs. Robolectric stays at sdk 34.
- `InstallSource.PLAY` (`com.android.vending`) and a pure `UpdatePolicy` per source. On PLAY,
  `UpdateCheckRepository` never fetches (`UpdateCheckOutcome.NOT_ALLOWED`), loads no stored
  `latest_version`, ignores `auto_check_enabled`, is never stale and writes no preference;
  `UpdateState` also ignores a GitHub version for PLAY. `AppContainer` skips the start-up check,
  `MainActivity` guards the check and the toggle and opens `market://details?id=…` (web listing on
  `ActivityNotFoundException`). The dashboard shows only "Phone app version: …, updated by Google
  Play" in Updates and no prompt; the card reads "Update from Google Play" with the Play delay line,
  no "Other sources" and no uninstall advice. Onboarding uses `onboarding_disclosure_play`.
- `play-release.yml` signs with the `PLAY_UPLOAD_*` secrets (mapped onto `KEYSTORE_*`), failing with
  a message naming the four when any is empty, and checks the alias with keytool.
- Privacy policy (effective 2026-10-26, contact pebblentn@mg.mijnesite.be and the issues page),
  Data safety, privacy review, manifest comment and listing text rewritten to match the code; no
  online rule updates claimed.
- `tools/play_store_graphics.py` (+ `tools/test_play_store_graphics.py`): phone screenshots cropped
  to 1080×2160 through background rows only (1: 108 top / 12 bottom, 2: 81 / 39, 3: 88 / 32; the
  status bar is gone and no text is cut), `4.png` and `5.png` watch composites (×4 nearest-neighbour,
  DejaVu Sans Bold captions), `featureGraphic.png` 1024×500. Two runs give identical bytes.
  `scripts/test-all.sh` runs the unit tests and `--check` with python3 or the pebble tool's Python,
  whichever has Pillow, and prints a skip note otherwise; it also parses the workflows as YAML.
- README "Distribution" lists Google Play ("coming soon"), GitHub releases, F-Droid, Obtainium and
  the one-signature note. The watch QR encodes `https://github.com/optio/PebbleNTN#distribution`
  (47 bytes, still version 3-L, 29×29); About's link text is "github.com/optio/\nPebbleNTN".
- `docs/PLAY_CONSOLE.md` (new) and `docs/RELEASE_CHECKLIST.md` (store submission, Android 16 checks).
- REQ-ANDROID-013/018/020 and REQ-WATCH-017/020 amended, REQ-ANDROID-022 added;
  `SecurityPrivacy.md` holds both disclosures, `BuildRelease.md` and `WatchUI.md` updated;
  `MANIFEST.sha256.json` resynced (README.md is protected too).

- Revision 1 (all store images from the current build; F-Droid shares them): the phone screens are
  rendered from the current app by `StoreScreenshotsTest` (Robolectric native graphics, 1080×2160,
  a Play install with a connected Pebble Time 2; skipped unless `PEBBLENTN_STORE_SCREENSHOTS_DIR`
  is set) into `tools/play-store-sources/phone/`; the watch screens by the new
  `capture_screenshots.py --store` (no wipe, `SETTINGS` messages) into
  `tools/play-store-sources/watch/`. The graphics script builds `phoneScreenshots/1.png`–`6.png`
  (four app screens, two watch images) and the feature graphic from those folders. The
  `pebblentn-api34` AVD could not start: this WSL no longer exposes KVM ("x86_64 emulation currently
  requires hardware acceleration"), so no device screenshot or `adb install -i com.android.vending`
  was possible.

**Library versions.** No new library. The graphics script uses the Pillow 12.3.0 that comes with the
pebble tool; the system Python has none.

**Commands executed.** `android/gradlew -p android :app:testDebugUnitTest` (baseline: 479 tests,
0 failures; scoped update/ui runs); `./gradlew verifyReleaseTargetSdk` (at 36 and a temporary 35);
the pebble tool's Python running `tools/play_store_graphics.py` (twice) and `--check`,
`watchapp/tools/gen_connect_qr.py` and a QR decode of the PNG and of emulator screenshots;
`pebble build` (aplite free heap at load 3615 B, was 3597 B); `pebble install`/`emu-button`/
`screenshot` on basalt and aplite, then `pebble kill`; `scripts/validate-spec-assets.sh`;
`scripts/test-all.sh` (exit 0; `testDebugUnitTest` and `testReleaseUnitTest` 500 tests each, 0
failures); a local `:app:bundleRelease` signed with a throwaway upload key through the `KEYSTORE_*`
variables (verified by jarsigner, then deleted); `:app:assembleDebug`.

**Known blockers.** No Android emulator in WSL: the Android 16 checks (edge-to-edge with 3-button
and gesture navigation, predictive back in the rule editor, a navigation session through PebbleKit 2)
run on the maintainer's phone over wireless adb at Build and Test. The Play behaviour itself can only
be seen on a Play install (internal testing track). context7 was unavailable (invalid API key); the
Android 16 behaviour changes were read from developer.android.com.

**Next atomic task.** Build and Test: the Android 16 phone checks with the debug APK.

## Watch settings synced with the phone app, with previews (2026-10-25, #102)

**Milestone:** post-M12 enhancement across the protocol, the watchapp and the phone app (new
REQ-WATCH-025 and REQ-ANDROID-021; REQ-WATCH-012/014/015/016/022/024 and REQ-ANDROID-009 amended).

**Requirements implemented.**
- Protocol 1.3: event `SETTINGS` (4), keys 15 `SETTINGS_REVISION`, 16 `WATCH_PLATFORM`, 17
  `WATCH_CAPABILITIES`, 18–40 one per watch setting; the capability bits and platform values are new
  sections of `protocol/protocol-definition.json`, generated like the rest (`generate.py` extended).
- Watch: the 23 settings are one table (`settings_sync.{h,c}`, pure and host-tested: ranges,
  capabilities, defaults, persist keys, the revision decision; `revision.{h,c}`: the 0–99 wrap-around
  rule). `theme.c` stores them as one array, writes only changed values, and calls an edit handler on
  every watch edit (menus, the Shortcuts door, Touch, shortcut actions), which bumps the revision
  (persist key 28) and sends `SETTINGS`. `settings_sync_glue.c` writes and applies messages; `main.c`
  sends READY with the settings, keeps a one-message outbox (sent/failed handlers, one retry, then held
  until the next connection), resends on reconnect, and answers every phone `SETTINGS` once.
- FR8: New instruction pattern 0 is now "Short pulse", a new silent "Off" is value 5 and listed first; the Vibration shortcut toggles any pattern to Off and Off back to
  the last pattern (key 27 now 0–4, Short pulse by default).
- Changes asked for at Build and Test: fresh-install defaults are now vibration Off; early warning
  25 m, every update, Double, Medium; Touch On; Up, Swipe left and Swipe right the ETA toggle; Down and
  Tap Backlight now (`kDefaults` in `settings_sync.c`, mirrored in `WatchSettingsModel`). Stored values
  are kept, so only settings a user never changed take the new defaults. About is the first Settings
  row, in larger type, with a line that every setting can be changed on the watch or in the phone app
  and a feedback reminder. The phone's Watch settings row is now first in the Watch section.
- aplite fix found while checking those: the Shortcuts action list (three windows deep) stopped
  scrolling and faulted with the #102 heap. The Shortcuts door now frees its MenuLayer while the action
  list covers it and rebuilds it on the same row on appear. aplite heap at load: 3597 B.
- Phone: `WatchSettingsModel` (23 typed fields, rules mirrored from the watch), `WatchSettingsSync`
  (revision rule, merge, queue), `WatchSettingsMirrorRepository` (SharedPreferences
  `pebblentn_watch_settings`), `NavigationController` tracks "watchapp open" (settings received this
  session, cleared by the companion's app-closed callback or a failed send) and sends edits only then,
  through the new `WatchTransport.sendToOpenApp`, which never relaunches the watchapp. Watch settings
  screen and option lists with previews (greyscale basalt on aplite/diorite), a dashboard row.
- Previews: `capture_screenshots.py --previews` sets each value by a SETTINGS message (no wipe, so
  emery keeps its system touch) and writes 87 losslessly optimised PNGs (29 values × basalt, chalk,
  emery; 94,235 bytes) to `drawable-nodpi`; `PreviewCatalog` references each one statically, and the
  release APK keeps all 87.

**aplite memory (REQ-WATCH-025 NFR).** Measured on the aplite emulator with identical temporary
`heap_bytes_free()` logging in v0.0.76 and in this change (removed afterwards):

| Path | v0.0.76 | #102 |
|---|---:|---:|
| Free at load (build report, no logging) | 3916 | 3903 |
| Settings top menu | 1780 | 1764 |
| Settings > Vibration | 1036 | 1020 |
| Settings > Shortcuts | 1036 | 1020 |
| Settings > Shortcuts > action list | 440 | 424 |
| Settings > Colour | 1036 | 1020 |
| Settings > Glyph pack (after its menu) | fault | 1020 |

The sync costs 16 bytes on every path. The v0.0.76 glyph-pack door faulted on aplite with only ~200
bytes less code (it opens in the clean v0.0.76 build, so its margin was under ~200 bytes); it now
loads each preview glyph only while drawing it. Behaviour-neutral savings that pay for the sync: the
settings table replaced per-setting statics/getters/setters/load (−1 KB), name tables instead of
switches, table-driven top menu and vibration rows, one step helper for shortcut actions, the maneuver
bitmap lookup by arithmetic (checked at compile time against `package.json` order), and a phone edit
closes open settings doors back to the top menu instead of reloading each. The AppMessage buffers
were not resized: on the aplite emulator `app_message_open` with the 8200-byte maxima takes no app
heap, so there is nothing to win there.

**Commands executed.** `scripts/test-watchapp-unit.sh`; `pebble build` (all five platforms);
`scripts/generate-protocol.sh` and `--check`; `scripts/validate-spec-assets.sh`;
`android/gradlew -p android :app:testDebugUnitTest` (scoped and full), `:app:assembleDebug
:app:assembleRelease :app:lintDebug`; the pebble-tool Python running
`watchapp/tools/capture_screenshots.py --previews basalt chalk emery`; emulator checks with
`pebble send-app-message` and `pebble logs -vvv`; `scripts/test-all.sh`.

**Emulator verification (basalt, aplite).** A watch menu edit sends `SETTINGS` (revision moved on);
a newer phone `SETTINGS` (accent Red, invert off) changes the screen and is answered with revision
97 and those values; a stale one (revision 60) leaves the screen and is answered with the watch's
settings; `WATCH_READY` at launch carries protocol 1.3 and all 23 settings; with Off and the phone's
vibrate flag a maneuver change makes no vibration, with Short pulse it does, without the flag it does
not (QEMU's vibration trace). Not verified on the emulator: the resend on reconnect
(`pebble emu-bt-connection --connected yes` times out in Pebble Tool v5.0.40).

**Library versions.** No new library.

**Known blockers.** None. The Android screens and the phone side of the sync are covered by JVM and
Robolectric Compose tests only; no Android emulator runs in WSL, so the phone-to-watch path end to
end needs a phone and a watch.

**Next atomic task.** On a phone and a watch: edit a setting on each side while the other is away,
and check the reconnect resend and the queued edit arriving when the watchapp next opens.

## Shortcuts: UP/DOWN buttons and touch gestures on the navigation screen (2026-10-24, #12)

**Milestone:** post-M12 watch enhancement (new REQ-WATCH-024; REQ-WATCH-021 now points to it).
Watchapp, spec and docs only: no protocol, storage-format or phone-app change.

**#12 as re-scoped.** The issue predates several changes, so these replace its original assumptions:
- Touch browsing in the settings menus already shipped with #53 (REQ-WATCH-021); #12 is only the
  navigation screen, which keeps the system touch bridge off.
- The firmware maps a swipe right to BACK (not a swipe left), which is why the bridge stays off there.
- Five gestures (four swipes and a tap), not seven: the SDK has no double-tap or long-press
  recognizer.
- Touch is Off by default; Swipe left and right default to the ETA toggle once it is turned on.
- "Switch ETA / IN" is now "ETA: arrival time / time left", since "ETA / IN" became a label style
  (#13); the label style is an action of its own.
- There is no "RGB background" setting; the RGB setting is the backlight colour, added as "Next
  backlight colour" (RGB-backlight watches only). "Backlight now" was added too.
- The vibration action switches only the New instruction pattern.
- UP and DOWN get the same action list on every watch.

**What changed.**
- `shortcuts.{h,c}` (pure, host-tested): slots, the 15 actions and their labels, defaults, the
  action list with or without an RGB backlight, wrap-around cycling, the vibration toggle, the stored
  value check and the notice texts.
- `shortcut_apply.{h,c}`: runs an action through the existing setters, so the save is the menu's.
  Colours go through `row_for_accent`/`accent_for_row`, so black-and-white watches cycle Black/White.
- `theme.{h,c}`: persist keys 19 (Touch), 20–26 (one action per slot; missing → default, out of range
  → None) and 27 (last New instruction pattern that wasn't Off). Keys 1–18 are untouched.
- `main.c`: UP/DOWN single clicks; on emery a swipe and a tap recognizer on the navigation window, run
  only while Touch is On and `touch_service_is_enabled()`; a 1.5 s banner (`TextLayer`, the road
  colours swapped) whose timer restarts on the next action.
- `settings_window.c`: a Shortcuts row above About; a door with the Buttons section and, on emery
  while the watch delivers touch, the Touch section; one action list shared by every slot.
- `capture_screenshots.py`: About is now row 10; the shortcuts door and an action list are captured.

**aplite memory (beyond the plan).** The feature costs about 3.8 KB of aplite app RAM, and the
first build faulted on aplite: with the 116x116 install QR preloaded (1.8 KB) only 136 bytes were
left, so opening Settings failed. Three behaviour-neutral changes make it fit again:
- The QR resource is now its 29x29 module bitmap (`gen_connect_qr.py` `MODULE_PX = 1`, `1Bit`
  format) and `qr_code.{h,c}` draws each dark module as a 4x4 square, for the hint and About. The
  rendering is pixel-identical (0 differing pixels on basalt and chalk, hint and About), and each copy
  takes 168 bytes of heap instead of 1796.
- `settings_window.c` passes each menu's callbacks as a `static const` table to one `menu_create`
  helper, about 750 bytes less code.
- The navigation window releases its cached maneuver glyphs and the QR when another window covers
  it; the next draw reloads them, as after a glyph-pack change.

Measured on the aplite emulator with temporary logging (removed): Settings > Shortcuts > action list
and Settings > About both open without a fault, with roughly 600 and 800 bytes left, about the
margin the previous release had on its About path.

**Verification.**
- Host: new `test_shortcuts` (47 assertions); all watchapp host tests green.
- Build: all five platforms, no new warnings. aplite free heap at load 3940 bytes (was 7430; the QR
  and the release on cover win back more than that difference at run time).
- Emulator (screenshots in `watchapp/build/shots/`):
  - basalt: the Shortcuts row ("Up: None / Down: None") and a door with exactly the two button rows.
    UP/DOWN at the defaults change nothing (0 differing pixels). With Up = Invert colours, UP inverts
    the road area with the "Light on dark" banner at 0.2 s, gone 2.9 s later. A second UP 0.9 s
    after the first replaces the text and keeps the banner past the first timer.
  - aplite: the same two-row door; Shortcuts > action list and About open without a fault, and the
    connection hint redraws its QR on return.
  - emery: a door with Touch Off and no gesture rows; Touch On shows the five gesture rows. With
    Touch On and Tap = Next glyph pack, a tap changes the glyphs with the notice. With Touch Off, a
    tap and a swipe change nothing. The app stays open after a swipe right.
  - chalk: the door, the action list and the banner stay inside the bezel.

**Commands executed.**

```bash
./scripts/test-watchapp-unit.sh        # runner check, then with test_shortcuts: OK
(cd watchapp && pebble build)          # aplite, basalt, chalk, diorite, emery
python3 watchapp/tools/gen_connect_qr.py   # 29x29 module bitmap
./scripts/validate-spec-assets.sh      # OK (34 files) after the REQ-WATCH.md resync
./scripts/test-all.sh                  # "All tests finished." (429 JVM tests, lint clean)
```

**Blockers / open points.**
- The emery emulator delivers a VNC swipe as a tap (no touch movement reaches the watch: the
  system's own swipe-right-back in Settings does not react either), so the four swipe directions
  could not be checked there. On a Pebble Time 2: each swipe runs its own action, a swipe does not
  also run the Tap action, and touch is ignored with touch navigation off in the watch's settings.
- aplite does not receive AppMessages in the emulator (unchanged from v0.0.75), so the aplite
  checks ran on the connection-hint screen.

**Next atomic task:** on a Pebble Time 2, turn Touch on and check the swipes and the tap, and that a
swipe right never closes the app.

## Version comparison as the default update check (2026-10-23)

**Milestone:** post-M12 enhancement and correction to the Android update check. Android app, specs
and docs only; no protocol, storage or watch change.

**Requirements:** REQ-ANDROID-013 and REQ-ANDROID-018 amended (the GitHub check is an optional
extra; the version comparison is the default), REQ-ANDROID-019 amended (no more "best effort / not
with the Core Devices app"; the manual check's message combines both sources). `Pebble.md`
§"Companion limitation and synthesized readiness" corrected. Manifest resynced.

**What changed.**
- v0.0.74 showed on a phone with the Core Devices app that the phone does receive the watchapp
  version from WATCH_READY (once `companionApp` is declared), so the offline comparison works for
  every user and is now the default way PebbleNTN learns about a new version.
- The pure `updateCheckMessage` (`update/UpdateCheckMessage.kt`) picks the manual check's message
  from the GitHub outcome and the combined `UpdateState`: "PebbleNTN {version} is available."
  whenever `updateAvailable` (any leading `v` removed), even when the fetch failed; "PebbleNTN is up
  to date." only when neither source is newer; "Couldn't check for updates…" when the fetch failed
  and the watchapp shows no update. `MainActivity.checkForUpdate` uses it, so the message no longer
  contradicts the card. `update_check_available_version` replaces `update_check_available`.
- Shorter texts: the onboarding disclosure's network sentence and the weekly toggle hint present the
  offline check as the default and GitHub as optional. The stale item and the weekly question keep
  their texts and behaviour.
- KDoc and comments corrected (`UpdateCheckRepository`, `AppContainer`, the INTERNET comment,
  `NavigationController.scheduleAutonomousReady`, `WatchListenerService`, `NavigationControllerTest`):
  forwarding was confirmed in v0.0.74 with `companionApp` declared; the synthesized readiness stays
  as a fallback (auto-launch off, settle delay). Behaviour unchanged.

**Verification.**
- JVM: new `UpdateCheckMessageTest` (5). 429 tests green.
- The APK builds and passes lint. The texts were not run on an Android emulator here (it crashes
  WSL).

**Commands executed.**

```bash
./android/gradlew -p android :app:testDebugUnitTest --tests 'com.pebblentn.app.update.UpdateCheckRepositoryTest'   # runner check, 17 green
./android/gradlew -p android :app:testDebugUnitTest --tests 'com.pebblentn.app.update.UpdateCheckMessageTest'      # 5 green
./android/gradlew -p android :app:assembleDebug :app:lintDebug
./scripts/validate-spec-assets.sh      # OK (34 files) after the manifest resync
./scripts/test-all.sh                  # exit 0
```

**Blockers / open points.** None in code. The texts and the manual check's message are still to be
checked on a phone.

**Next atomic task:** on a phone, read the onboarding disclosure and the weekly hint, then run "Check
for updates now" with a newer watchapp installed and confirm the message names its version.

## Watchapp version in the dashboard status (2026-10-22)

**Milestone:** post-M12 enhancement to the Android dashboard. Android app only; no protocol, storage
or watch change.

**Requirements:** REQ-ANDROID-019 amended (the dashboard shows the last seen watchapp version, or
"Not received yet"). Manifest resynced.

**What changed.**
- The pure `watchAppVersionText` (`ui/dashboard/WatchAppVersionRow.kt`) gives "{version} (last
  seen)" for a stored version, shown exactly as stored, and "Not received yet" for none or blank.
- `DashboardScreen` takes a defaulted `watchAppVersion` and shows a "Watchapp version" `InfoRow`
  directly below "Watch"; `MainActivity` passes `updateState.watchAppVersion`, so the row follows
  the stored `watch_app_version` live. Three new string resources.
- `InfoRow` is now a compact column (overline in `labelMedium`, value in `bodyLarge`, 16 dp × 6 dp
  padding) instead of a Material 3 `ListItem`, whose minimum height left big gaps between the Status
  rows. Same colours, dimming and 2-line ellipsis; the toggle rows and the access chip are unchanged.
- Use: with the Core Devices Pebble app, "Not received yet" after opening the watchapp means
  watch→phone messages do not reach PebbleNTN.

**Verification.**
- JVM: new `WatchAppVersionRowTest` (3). 424 tests green.
- The APK builds and passes lint (no new warnings). The row and the tighter spacing were not run on
  an Android emulator here (it crashes WSL).

**Commands executed.**

```bash
./android/gradlew -p android :app:testDebugUnitTest --tests 'com.pebblentn.app.ui.dashboard.UpdateCardTest'           # runner check, 3 green
./android/gradlew -p android :app:testDebugUnitTest --tests 'com.pebblentn.app.ui.dashboard.WatchAppVersionRowTest'   # 3 green
./android/gradlew -p android :app:assembleDebug :app:lintDebug
./scripts/validate-spec-assets.sh      # OK (34 files) after the manifest resync
./scripts/test-all.sh                  # exit 0
```

**Blockers / open points.** None in code. The layout is still to be checked on a phone.

**Next atomic task:** on a phone, check the "Watchapp version" row and the tighter Status rows, then
open the watchapp with the original Pebble app and with the Core Devices app and note what the row
shows.

## Phone app update found by comparing versions; "Update from {source}" (2026-10-22)

**Milestone:** post-M12 enhancement to the #94 update UI, in the watchapp and the Android app. No
protocol change (still 1.2): the phone now reads key 11, which WATCH_READY has always carried.

**Requirements:** REQ-WATCH-023 amended (effective update version), REQ-ANDROID-019 (update from the
watchapp version, best effort) and REQ-ANDROID-020 (install source and the update card) new,
`Protocol.md` notes the WATCH_READY version. Manifest resynced.

**What changed.**
- Watch: the Pebble-free `version_compare.{h,c}` holds the strict version rule (optional `v`, 1–9
  digits per part, nothing else; missing parts are 0; unparsable is never newer) and
  `version_effective_update`. `main.c` derives the effective update version from keys 16, 17 and
  `APP_VERSION_STR` and uses it for the notice (and key 18), the idle text and the launcher subtitle.
  No persist key added.
- Phone: `AppVersions.parseStrict` / `isNewerStrict` beside the unchanged tolerant pair.
  `ProtocolCodec.watchAppVersion` reads key 11 of a WATCH_READY; `NavigationController` reports it
  through `onWatchAppVersion` for genuine messages only; `UpdateCheckRepository.recordWatchAppVersion`
  stores it (`watch_app_version`, written only on change). `UpdateState.updateAvailable` is "GitHub
  newer or watch strictly newer", and `effectiveLatest` (the higher) feeds the card and key 14.
- Phone card: `InstallSources` maps the installer package to GitHub, F-Droid or Obtainium (detected
  once in `AppContainer`); the pure `updateCardModel` picks the main source, the other two and the
  F-Droid delay line. The card reads "Update from {source}" with "Other sources" (a one-time pick in a
  dialog); `MainActivity.openUpdateSource` opens the release page, the F-Droid page, or Obtainium
  (falling back to its website). The manifest's `<queries>` lists Obtainium's packages so its launch
  intent is visible on Android 11+.

**Verification.**
- Host tests: new `test_version_compare` (38 assertions).
- JVM: `AppVersionsTest` (3 new), `UpdateCheckRepositoryTest` (5 new), `ProtocolCodecTest` (3 new),
  `NavigationControllerTest` (2 new), new `InstallSourceTest` (3) and `UpdateCardTest` (3). 421 tests
  green.
- Emulator, basalt, chalk, emery and diorite (watch 0.0.71, key 11 = 0.0.70, bit 4 clear): the notice
  appears once, the idle text shows the update, the launcher subtitle reads `Update: 0.0.71`; with
  key 11 = 0.0.71 the usual idle text and the hint return.
- The card was not run on an Android emulator here (it crashes WSL); its model is unit tested, and
  the APK builds and passes lint.

**Commands executed.**

```bash
./scripts/test-watchapp-unit.sh        # baseline green, then green with test_version_compare
./android/gradlew -p android :app:testDebugUnitTest --tests ...   # scoped classes, green
./android/gradlew -p android :app:assembleDebug :app:lintDebug
./scripts/build-watchapp.sh
pebble wipe; pebble install/send-app-message/emu-button/screenshot --emulator {basalt,chalk,emery,diorite}
./scripts/validate-spec-assets.sh      # OK (34 files) after the manifest resync
./scripts/test-all.sh                  # exit 0
```

**Blockers / open points.**
- ~~With the Core Devices Pebble app WATCH_READY never reaches the phone, so the phone side has no
  effect there.~~ Corrected 2026-10-23: v0.0.74 confirmed on a phone that the Core Devices app
  forwards WATCH_READY (with `companionApp` declared), so the phone side works there too and is the
  default update check; the watch side still covers any companion that does not.
- `pebble wipe` was needed because the #94 checks had left key 18 = `0.0.71` in the emulator.

**Next atomic task:** check the update card, "Other sources" and the three destinations on a phone.

## Phone app update notice on the watch (2026-10-22, #94)

**Milestone:** post-M12 enhancement across the protocol, the Android app and the watchapp. Protocol
1.1 → 1.2 (minor: optional key and flag bit, so either side can update first).

**Requirements:** REQ-WATCH-023 (new), REQ-WATCH-019 and REQ-WATCH-020 amended, REQ-ANDROID-017 and
REQ-ANDROID-018 (new), `Protocol.md` at 1.2. Manifest resynced.

**What changed.**
- Protocol: flag bit 4 `PHONE_UPDATE_AVAILABLE` and key 14 `LATEST_PHONE_VERSION`, generated into
  `Protocol.kt` and `protocol.h` by `scripts/generate-protocol.sh`.
- Phone: `ProtocolCodec.encodeState` takes the latest version and sets bit 4 and key 14 (no leading
  `v`) on every state message; `NavigationController` reads it on each send from `AppContainer`'s
  provider (the update check's latest version while an update is available). The reducer is unchanged.
- Phone dashboard: `UpdateCheckRepository` exposes `lastCheckMillis` and `isCheckStale` (never, or
  over 30 days). The pure `UpdatePrompt` decides between the stale-check card (first on the
  dashboard; the "Check for updates now" row leaves Updates meanwhile) and, after a check from that
  card with weekly checks off, the "Check for updates automatically every week?" question.
- Watch: the Pebble-free `update_notice.{h,c}` holds the recording rule, the show/defer/skip
  decision and the idle text; `update_notice_window.{h,c}` is the notice (About's black-on-white
  look, 10 s or any button, no vibration or light). `main.c` persists keys 17 (latest version) and
  18 (shown for), shows the update idle text, and opens the notice after "no navigation" or a stop
  that keeps the app open. `glance_text` adds `Update: <version>` as the subtitle
  fallback.
- Watch, round screens: the full-screen message now picks its font against the circle, because the
  five-line update idle text clipped on chalk. Long messages on chalk may use a smaller font.

**Verification.**
- Host tests: new `test_update_notice` (25 assertions), extended `test_glance_text` (6 new).
- JVM: `ProtocolCodecTest` (3 new, 1 updated for minor 2), `UpdateCheckRepositoryTest` (5 new),
  new `UpdatePromptTest` (4), `NavigationControllerTest` (1 new). 402 tests green.
- Emulator, basalt, chalk, emery and diorite: the notice, the 10 s close, the close on SELECT and
  BACK without acting behind it, no notice after a relaunch, again for a newer version, none during
  a route, then on stop, both idle texts within the bezel, the launcher subtitle.
- The dashboard was not run on an Android emulator here (it crashes WSL); `UpdatePrompt` is unit
  tested and the APK builds.

**Commands executed.**

```bash
./scripts/generate-protocol.sh         # regenerated Protocol.kt and protocol.h
./scripts/test-watchapp-unit.sh        # baseline green, then green with the new tests
./android/gradlew -p android :app:testDebugUnitTest --tests ...   # scoped classes, green
./scripts/build-watchapp.sh            # all five platforms build
./android/gradlew -p android :app:assembleDebug
pebble install/send-app-message/emu-button/screenshot --emulator {basalt,chalk,emery,diorite}
./scripts/validate-spec-assets.sh      # OK (34 files) after the manifest resync
./scripts/test-all.sh                  # exit 0
```

**Blockers / open points.**
- Resolved in Build and Test loop-back 1: the launcher cut `Update phone app to 0.0.71` after about
  16 characters, so the subtitle is now `Update: 0.0.71` (the user's choice, 2026-10-22). The full
  version is readable on basalt, chalk, emery and diorite in the emulator.
- The local Pebble emulator drops a session after some seconds, also with the unchanged HEAD build,
  so the checks ran as short sessions and the 10 s timeout check needed retries.

**Next atomic task:** check the dashboard on a phone.

## About shows the last connected phone app version (2026-10-21, #103)

**Milestone:** post-M12 watch enhancement (REQ-WATCH-020 amended). Watch-side only: no protocol,
generated-constant or Android change.

**Requirement:** About names both versions, so a report says which phone build the watch last
talked to (and #94 can later build on it).
- `Watchapp 0.0.68` (was `Version …`);
- `Phone app 0.0.67 (last seen)`, or `Phone app: never connected`;
- `Protocol 1.1` and the status line, unchanged.

**Design.**
- The phone already sends its version as key 11 (`APP_VERSION`) with every message. A new pure unit,
  `phone_version.{h,c}`, holds the recording rule: a 16-byte cap, empty means none, and "changed?".
  It is host-tested by `tests/test_phone_version.c`.
- `main.c` records the version from any inbound message and persists it under key 16 (theme.c owns
  1–15), writing only when it changed, to spare flash. It loads it at startup, so the version is
  still shown after a relaunch and while the phone is out of range. A failed write is logged.
- About formats it once when it opens, like the status line; it does not refresh while open.
- The details buffer grows from 80 to `ABOUT_DETAILS_LEN` (128). The worst case, 16-byte versions
  on both sides with `Pebble app not connected`, is about 105 bytes.
- The About row's subtitle in the settings menu stays the watchapp version.

**Verification.**
- Host tests: the new `test_phone_version` and the extended `test_about_text` (never connected for
  NULL and empty, the worst case fits uncut, small-buffer truncation).
- Emulator, on basalt, chalk, emery and diorite:
  - a fresh install shows `Phone app: never connected`;
  - after a message with key 11, `Phone app 0.0.67 (last seen)`;
  - after a relaunch without the phone, the same version with `Phone app not answering`;
  - the screen scrolls to the link and stays inside the bezel on chalk.
- On basalt, also: a new version sent while About is open leaves it unchanged until reopened, and
  the About row's subtitle is still `0.0.68`.
- On 144-wide screens the phone line wraps onto a second line at a word boundary; nothing is cut.

**Commands executed.**

```bash
./scripts/test-watchapp-unit.sh        # baseline green, then green with the new and extended tests
./scripts/build-watchapp.sh            # all five platforms build
pebble install/send-app-message/emu-button/screenshot --emulator {basalt,chalk,emery,diorite}
./scripts/validate-spec-assets.sh      # OK (34 files) after the manifest resync
./scripts/test-all.sh                  # PASS; protocol constants unchanged
```

**Blockers:** none. The local Pebble emulator sometimes stopped answering mid-session (the HEAD
build did too), so the emulator checks were run as short sessions with a restart between them.
**Next atomic task:** refresh the published `screenshots/settings-about-*.png` with
`watchapp/tools/capture_screenshots.py`.

## Google Maps "toward <road>" cards take the arrow from the icon (2026-10-19, #104)

**Input:** a full diagnostics export (app 0.0.64–0.0.66, Google Maps 26.42, Android 12, phone
en-US, Maps showing Traditional Chinese roads). It is not committed because it contains personal
data; the fixtures use replaced roads.

**Bug:** `google-maps-toward-en` (a bare `toward <road>` card) always produced STRAIGHT. Google Maps
also uses that card for real maneuvers shown only by the large icon. 5 occurrences carried
`maneuver_off_ramp_u_turn_left` (a confident match: 3.0, runner-up 38.2), so the watch showed a
straight arrow for a U-turn. `google-maps-continue-zh` (`前往…`) had the same shape.

**Fix (rule data only):** both rules now use a `maneuverMap` on `iconDrawable` with
`"default": "STRAIGHT"`.
- The mapping is a verbatim copy of `google-maps-icon-step`'s. `IconCandidates` builds the device's
  icon table from every icon map in precedence order, and these rules (priority 40/50) sit above
  icon-step (35), so any difference would change icon meanings everywhere.
- Without a matched icon, the result is straight, as before.
- Rulesets bumped to `google-maps-en-2026.10.19` and `google-maps-zh-2026.10.19`.

**Rest of the export:** replayed through `tools/rule-workbench` against the current rules, nothing
else is new.
- The 20 unmatched title-less cards now match `google-maps-icon-step-no-distance` (#95).
- The 31 ETA-less cards get their ETA.
- The 31 non-maneuver notifications still match nothing.

**Tests:** five new fixtures in `rules/fixtures/google-maps.json`.
- toward + U-turn icon, with and without a title → `UTURN_LEFT`;
- toward + depart icon → `STRAIGHT`;
- `前往…` + a turn icon → `RIGHT`, and + the depart icon → `STRAIGHT`.

Against main's rules the three maneuver-changing fixtures fail (`STRAIGHT`); with the fix all 185
pass.

**Commands executed.**

```bash
python3 tools/rule-workbench/workbench.py regression   # google-maps 185/185, others unchanged
./scripts/test-all.sh                                  # PASS, incl. GoogleMapsRulesRegressionTest
```

**Blockers:** none. **Next atomic task:** none for #104.

## Early-warning vibration (2026-10-19, #99)

**Milestone:** post-M12 watch behaviour enhancement (new REQ-WATCH-022; REQ-WATCH-009, REQ-WATCH-016
and `WatchUI.md` amended). Watch-side only: no protocol or Android change.

**Requirement:** a buzz as the next maneuver comes within a chosen distance.
- Distance: Off (default) / 10 / 25 / 50 / 100 / 200 m. Imperial labels show round feet (30 … 650 ft);
  the threshold itself stays in metres.
- Repeat: **Once** (default) per instruction, or **Every update** at or under the threshold.
- Its own pattern (default Double, no Off) and strength (default Medium), so it feels different from
  the new-instruction buzz.

**Design.**
- The decision is a pure unit, `early_warning.{h,c}`, host-tested by `tests/test_early_warning.c`.
  It keeps one value per instruction: the distance it last warned at (-1 = not yet). New info
  re-arms it.
  - Once fires while that value is -1. Every update fires when the distance differs from it, so a
    resend of the same distance is quiet.
- **Precedence:** when an update is both new info and inside the threshold, the new-instruction buzz
  (watch pattern, or the phone's maneuver-change pulse) wins and counts as the warning.
- **Not fired:** transit rides, unknown distance (-1). The state resets on stop and on
  no-active-navigation.
- **Settings:** in `theme.{h,c}` under new persist keys 12–15. Existing keys 8–9 are untouched, so
  earlier settings carry over. `vibe_play(pattern, intensity)` is now shared by both buzzes.
- **Menu:** "Vibrate on update" and "Vibration strength" are replaced by one **Vibration** row
  ("Double / Warn 50 m"). It opens a door with a *New instruction* and an *Early warning* section.
  Repeat/Pattern/Strength appear only once a distance is chosen; changing a buzz row previews it.
  The top-level menu is now 10 rows, and `capture_screenshots.py` row indices were updated.

**Commands executed.**

```bash
./scripts/test-watchapp-unit.sh     # PASS, incl. new test_early_warning
./scripts/build-watchapp.sh         # all five platforms build
./scripts/validate-spec-assets.sh   # PASS (REQ-WATCH.md, WatchUI.md hashes resynced)
./scripts/test-all.sh               # PASS
```

**Emulator verification** (basalt, chalk, emery), with a temporary `APP_LOG` in the two buzz
functions, removed before commit:
- A scripted route at 50 m:
  - Once: quiet at 300/60, a warning at 50, quiet on the 50 resend and at 40.
  - A new instruction arriving at 30 with no new-instruction buzz → warning, then quiet at 20.
  - Transit at 0 → quiet.
  - Every update: a warning at 50/40/30, quiet on the 50 resend.
  - With the new-instruction pattern Single, a new instruction at 30 plays only that buzz; the
    resend is quiet and 20 warns.
- Menu rendering (round headers on chalk included), and persistence across a reinstall.

The motor itself is a hardware check (release checklist).

**Blockers:** none. **Next atomic task:** on-wrist check of the two buzzes' feel.

## Share diagnostics: a superseded export can no longer replace the chosen one (2026-10-18)

**Bug:** the v0.0.67 release run failed on `ShareDiagnosticsViewModelTest`, and the failure was a
real race.
- **What happened:** when the user picks "rules only" while the initial full export is still
  building, the full build is cancelled. Cancelling is cooperative, though: a build whose database
  reads had already finished on a Room thread ran its last lines anyway.
- **Effect:** it overwrote the state and the attachment. The email could carry the full export,
  with street names, under a rules-only choice.

**Fix:** each build takes a generation number, and only the latest build may publish its state
(checked inside the atomic state update) or its payload. `payloadJson()` returns nothing from a
superseded build.

**Tests:** a deterministic test holds the first full build after its queries, past its last
suspension, while rules-only completes, then releases it.
- It fails on the old view model and passes on the fix, three runs each in the debug and release
  variants.
- The existing test also checks the attachment now.

## Google Maps transit: boarding and get-off cards, from shared user rules (2026-10-18)

**Input:** a user shared two custom rules (rules export, app 0.0.64, Android 16, en-US) and three
full diagnostics exports. Each export has one grouped event that was unmatched before those rules,
all from Google Maps 26.41 on the transit card:
- `Take the <line>` / `<stop> · Departs 19:57` (×327);
- `Get on the <line>` (×23);
- `Get off at <stop>` / `Next stop · 2 min` (×155).

**Rules (`google-maps-en-2026.10.18`):** the user's rules, adapted to the bundled conventions:
- **`google-maps-transit-board-en`:** `Take the …` / `Get on the …` becomes TRANSIT. The road line
  is the title and the text on two lines, as the user had it.
  - It also requires `Departs` in the text, so `Take the exit` and `Take the pedestrian crossing`
    stay road steps.
- **`google-maps-transit-get-off-next-stop-en`:** TRANSIT with 1 stop left.
- **`google-maps-transit-get-off-en`:** without `Next stop`, it takes the stop count from the text
  when there is one.
- **Language and ETA:** the rules are English only (the user's had no locale) and gain the ETA from
  subText. There is no distance: the user's rules read it from combinedText, which holds none.
- **Priority:** 203–204, next to `transit-ride` and above `arrive`, so a stop named like a
  destination stays transit.

**Workbench:** it now implements `boundedJoin`, as the Kotlin engine does (REQ-RULE-016 lockstep).

**Spec:** REQ-RULE-016 amended; manifest refreshed.

**Tests:**
- 6 fixtures (3 sanitized captures), with workbench regression at 180/180.
- All three exports replay as TRANSIT with the ETA.

## Google Maps: motorway exits and merges, title-less classic cards, classic ETA (#95) (2026-10-16)

**Input:** two full diagnostics exports, both Google Maps, phone locale en-US.
- **US drive:** ProgressStyle card, Android 17, 74 unmatched. It was recorded before v0.0.60, so
  the events carry no versions.
- **Taiwan drive:** classic card, Android 12, Google Maps 26.42, app 0.0.64, 9 unmatched. Maps
  switches between Traditional Chinese and English.

Both were replayed through the current rules with the workbench engine, and the findings are in
#95, sanitized.

**Rules (`google-maps-en-2026.10.16`, `google-maps-any-2026.10.16`):**
- **New English rules:**
  - `take-exit` (SLIGHT_RIGHT);
  - `take-exit-left` (`on the left`, SLIGHT_LEFT);
  - `merge` (`merge onto`, STRAIGHT);
  - `exit-parking` (`exit the parking lot`, STRAIGHT).

  Each comes in two variants: the ProgressStyle card and the classic card with a distance title.
  They sit below the lane, turn and keep rules, so those keep their side.
- **Before this:** the exits and merges matched the destination-approach fallback and showed
  **ARRIVE** on the motorway.
- **Destination-approach:** the fallback now skips any step that starts with a maneuver verb, so
  an unknown verb stays unmatched and shows in diagnostics.
- **`google-maps-icon-step-no-distance` (any):** the first classic card of a step has no title.
  This rule takes the arrow from the matched icon, with no distance. Status cards carry no icon, so
  they still match nothing.
- **English ETA:** the pattern also reads the classic `… · 07:40 ETA`. `toward-en` gains an ETA.
- **Left open:** a ProgressStyle title that holds only the destination name, with no distance,
  stays unmatched.

**Replay with the new rules:**
- **US drive:** every unmatched maneuver card is now matched: 64 of 74. The 10 left are 7 cards
  with the destination name alone and 3 "Rerouting..." cards from before #51.
- **Taiwan drive:** 9 of 9 matched, and no previously matched card changed.

**Tests:** 17 new fixtures (captures and synthetic); 13 of them fail on the old rules. The
workbench regression passes 174/174, and `GoogleMapsRulesRegressionTest` passes.

## Accent-colour menu previews each colour (#81) (2026-10-14)

**Watchapp:** on colour watches the focused row of the accent list is filled with that accent and
its text uses the same luminance rule as the navigation panel (`accent_swatch`,
`accent_swatch_text` in theme.c), so scrolling previews each colour. The white row is framed, as
white on the white list would hide the focus. Black-and-white watches keep the stock highlight
(their list is Black and White only).

**Spec:** REQ-WATCH-011 amended; manifest refreshed.

**Screenshots:** regenerated for every platform; new `settings-accent-colour-list-white` shot.
Checked: green with white text, cyan with black text, white framed, on all three sizes.

## Navigation screen: arrow and distance evenly spaced (#80) (2026-10-12)

**Bug:** on the Pebble 2 a short distance ("80 m") sat against one edge and the arrow against the
other, with a wide gap between them. The arrow was centred in a fixed third and the distance
aligned to the opposite edge, whatever its width.

**Watchapp:**
- **`panel_layout`** (new pure unit, host-tested): places arrow and text as one group with three
  equal spaces (outer edge, between, outer edge); a lone arrow or lone text is centred; content
  wider than the band is clamped.
- **`panel_update_proc`:** the font is still the largest that fits two thirds of the band (long
  values stay large); the value and unit are measured and the wider line sets the text width.
  Arrow side (REQ-WATCH-011) and the round inset are kept.

**Screenshots:** regenerated for every platform. New short-distance shots (80 m, arrow right and
left) show the spacing; `capture_screenshots.py` takes a distance per update.

**Spec:** `WatchUI.md` describes the even spacing; manifest refreshed.

## AGP 8.13.2 and Gradle 8.13: R8 reads Kotlin 2.3 metadata (#91) (2026-10-12)

**Why:** release builds warned "R8: An error occurred when parsing kotlin metadata". Kotlin 2.3
needs R8 8.13.19+ (developer.android.com/build/kotlin-support); AGP 8.10.0 bundled R8 8.10.21
(Kotlin 2.2).

**Versions (newest stable compatible, per the selection policy):**
- **AGP 8.10.0 → 8.13.2:** newest stable 8.x; its R8 supports Kotlin 2.3. AGP 9 is a larger
  migration (built-in Kotlin, new DSL defaults) and is left for later.
- **Gradle 8.11.1 → 8.13:** the minimum for AGP 8.13; the wrapper was regenerated with
  `./gradlew wrapper` and pins `distributionSha256Sum`.

**Verification:**
- `assembleRelease` shows no R8 metadata warning and no new warnings; `./scripts/test-all.sh`
  passes.
- **Emulator smoke test:** a minified build (made debuggable locally, not committed), German
  Google Maps for 120 s. Rules matched and icons were recognised (`maneuver_on_ramp_normal_right`,
  …), no crashes. The #86 grouping stored the 72 notifications as 14 events.

## Uninstalled navigation apps listed as no longer installed (#88) (2026-10-11)

**Bug:** Amap, uninstalled, still showed under Installed (no icon, switch on), and the dashboard
counted it. Discovery creates a settings row per installed catalog app and never revisits it;
the install receiver ignored uninstalls.

**Fix:**
- **Rows are kept** so the on/off choice returns with a reinstall; `AppEnablement.installed`
  says whether the app was installed at the last discovery.
- **Navigation apps screen:** Installed lists installed apps only; an uninstalled one is listed
  under Also supported like any app that isn't installed, in its usual order (directions first,
  then alphabetical), without a label.
- **Dashboard:** counts installed apps only.
- **Receiver:** `ACTION_PACKAGE_FULLY_REMOVED` re-runs discovery (`PACKAGE_REMOVED` also fires
  during an update). Discovery also runs when PebbleNTN returns to the foreground.

**Tests:** repository (not installed, choice kept on reinstall, any package keeps it installed),
receiver, catalog order, `NavigationAppsScreenTest` (Compose).

## Debug history groups repeated notifications; retention 1000 (#86; REQ-DEBUG-013) (2026-10-11)

**Why:** in #83's log, 500 events held a quarter of an hour of driving. Google Maps reposts its
card every few seconds with a new distance: 406 of the 500 were distinct, but only 22 once numbers
are ignored. The export was also capped at 500 events (`buildCapped`) or 200 (`build`), whatever
the retention.

**Android:**
- **Grouping:** `DebugEventGrouping.key` hashes the package, channel, category, template, the
  text fields with numbers replaced, the icon result (numbers replaced), the disposition and
  matched rule, and the #84 versions. `DebugEventDao.insertOrGroup` adds one occurrence to the
  latest event when the key matches, keeping the first snapshot and the latest one, in one
  transaction. Only consecutive repeats group; a change of unit ("2,6 km" → "900 m") starts a new
  event.
- **Room v8** (`MIGRATION_7_8`): `groupKey`, `occurrences` (default 1), `lastEventTimestamp`,
  `lastReceivedTimestamp`, `lastSnapshotJson`. Ordering and trimming use the latest received time.
- **Retention:** the default goes from 500 to 1000 events; the limit counts events (groups).
- **Export schema 3:** `occurrences`, `firstSeenMillis`, `lastSeenMillis`, `lastSnapshot`
  (redacted like `snapshot`). Both export paths follow the retention.
- **UI:** the history row shows the time span and "×N"; the detail shows the count, last seen and
  the latest title, text, sub text and big text.

**Note:** the dashboard's "share to help" count now counts unmatched events, that is groups.

**Spec:** REQ-DEBUG-013, REQ-ANDROID-008 (1000), `Database.md`, `ExportFormat.md`,
`000-overview.md`, `PRIVACY_REVIEW.md`; manifest refreshed.
`docs/PebbleNTN-Consolidated-Spec.md` is a July snapshot and was left as is.

## Google Maps classic card: no blank watch without an icon match (#83) (2026-10-11)

**Finding:** a user's privacy-safe export (German, Android 15) had 500 Google Maps classic cards,
all unmatched and all with `iconMatch` null, so the watch stayed blank for the whole drive.
- **Not R8:** a minified release build (made debuggable locally, not committed) on the capture
  emulator recognised Google Maps 26.14's icons (`maneuver_on_ramp_normal_left 3.1`, …), and
  recorded the #84 versions per event correctly.
- **The drive predates v0.0.59:** it was recorded on 2026-10-11 12:06–12:21 UTC, after v0.0.58 but
  before v0.0.59 (15:56), so on 0.0.58 or older; the export only names the version at export time.
  #84 now records the version per event, so the next log will say.

**Changes:**
- **Fallback arrow:** `google-maps-icon-step` no longer requires `iconDrawable`. A classic card
  without a matched icon shows distance, road and ETA with the fallback glyph (UNKNOWN), as
  CoMaps and Organic Maps already do (`google-maps-any-2026.10.11`).
- **Failures are kept:** an exception in the recognizer becomes the diagnostic
  `error: <type>: <message>` (message cut at 120 characters) instead of nothing.
- **Event detail:** the technical details show the matched icon and the match diagnostic.
- **Fixtures:** `classic-no-icon-no-match` became `classic-no-icon-fallback-arrow`; two German
  classic cards from the export (redacted, NBSP kept) added.

**Not done:** collapsing near-identical unmatched events so a full drive fits the 500-event
history; left for later.

## Versions recorded per debug event (#84; REQ-DEBUG-012) (2026-10-11)

**Why:** a shared log (#83) couldn't be tied to the Google Maps build it came from, and the export
named only PebbleNTN's version at export time, although the history survives app updates.

**Android:**
- **Per event:** `notification_debug_event` gains PebbleNTN's and the navigation app's version name
  and code (Room v7, `MIGRATION_6_7`, nullable for older rows). The unused `activeRulesetVersions`
  column now holds the bundled rulesets that have rules for the package.
- **Source:** `SystemEventVersionsProvider` reads the navigation app's version from the package
  manager (visible through `<queries>`); `AssetRuleRepository.rulesetVersions` keeps each bundled
  ruleset's version. A failing lookup still records the event, without versions.
- **Export schema 2:** `metadata.appVersionCode`, and a `versions` object on every event, kept
  unredacted in privacy-safe exports (not personal data).
- **Event detail:** the technical details show the three versions.

**Spec:** REQ-DEBUG-012; `Database.md`, `ExportFormat.md`, `PRIVACY_REVIEW.md`; manifest refreshed.

**Tests:** migration 6→7, repository round trip and failing lookup, export per mode,
`RulesetVersionsTest`.

## Touch in the watchapp's settings menus (#53) (2026-10-10)

**Watchapp:**
- **Opt-in on emery (Pebble Time 2):** `app_touch_navigation_enable(true)` in `init()`. The system
  touch bridge then makes the settings menu, its sub-lists and About scroll, select and go back by
  touch, while the watch's system touch navigation is on and only then. The watchapp adds no touch
  switch and handles no touch events itself.
- **Navigation window opts out:** `window_set_touch_bridge_disabled(s_window, true)`. The bridge
  maps a right swipe to BACK, which would close the app mid-route. Navigation-screen gestures
  are #12.
- **REQ-WATCH-021** added; manifest refreshed.

**Tooling:** `watchapp/tools/touch_emulator.py` sends taps and swipes to the emery emulator over VNC
with a stdlib RFB client, plus a `check` walk-through with screenshots. #12 can reuse it.

**Verification:**
- **Earlier emulator test:** #53's own emulator test of this exact change (two calls, same
  windows) passed: menu scroll, tap-to-highlight, tap-to-activate, swipe-right back, About scroll,
  and the navigation screen staying open.
- **This rerun was blocked:** after a `pebble wipe`, the SDK 4.33.1 emulator ignores touch
  everywhere, the launcher included, so system touch navigation is off. It has no Settings app to
  turn it back on, and the firmware console didn't answer on any serial port. The QEMU touch device
  itself is present and receives input. So the check script now never wipes.
- **Hardware check passed:** confirmed working on a Pebble Time 2 (2026-10-11), #53's acceptance.

The watchapp builds for every platform; `./scripts/test-all.sh` passes.

## OsmAnd German: road after "dann", remaining distance (#76) (2026-10-10)

A set of 28 custom German OsmAnd rules (a rules-only export, 0.0.57, de-DE) merged into
`rules/bundled/osmand/de.json`, now 29 rules.

**From the custom rules:**
- **Remaining route distance** as the secondary line on every rule, from bigText's summary line
  (`2,9 km • 13 min • 19:00 • 0 km/h` → `2,9 km`).
- **`-street` variants** per turn type (left / right, slight, sharp, keep), one priority step up.
  OsmAnd cuts the title at ", dann"; bigText's first line goes on with the next road and its length
  (`rechts abbiegen, dann B 1 Grunerstraße 400 m`), so the road line shows `B 1 Grunerstraße`.
- **`-then` variants:** the whole line when only a distance follows ("rechts abbiegen, dann 9 m").
- **`osmand-roundabout-street-de`:** `2 Ausfahrt L 33 nach Erftstadt`.
- **U-turn anchored after the title's bullet,** so the town Wenden in a road line can't trigger it.

**Kept from the bundled rules:**
- **Conditions and packages:** the broader conditions checked against OsmAnd's strings (#61) and
  all four packages (#54); the export was based on an older copy.
- **`osmand-straight-de` and `osmand-arrive-de`:** the export's `osmand-continue-de` is the same
  rule as `osmand-straight-de`.

**Simplified:** the custom road patterns fitted the text into the watch's 64 bytes inside each
regex (≤ 60 characters and ≤ 4 umlauts, else 32 characters at a word boundary). The merged rules
capture the whole road and the app fits it instead.

**App fix found on the way:**
- **The bug:** `ProtocolCodec` limited text to 64 UTF-16 characters, but the watch's buffers are
  64 bytes (road line) and 24 bytes (secondary line), and it copies bytes. A road with umlauts was
  cut mid-character.
- **The fix:** `fitText` now fits UTF-8 bytes on whole characters, backs off to a word boundary
  in the second half, and appends "…".

**Harness:** `notifications.parse_dumpsys` dropped multi-line extras, and OsmAnd's bigText is two
lines. It now reads a value to its closing parenthesis.

**Verified:**
- A German OsmAnd route-capture in Berlin: 114 cards. The merged rules give the road after "dann"
  and the remaining distance (e.g. `25 m • rechts abbiegen, dann` → `B 2 B 5 Alexanderstraße`,
  `3,3 km`).
- 11 new fixtures (5 from that capture).
- Workbench regression (OsmAnd 195/195), `OsmandRulesRegressionTest`, `ProtocolCodecTest` (+3),
  the harness tests (26), `./scripts/test-all.sh`.

## Arrows from the notification icon: CoMaps, Organic Maps, Google Maps' classic card (#74) (2026-10-07)

These cards carry the turn only in their large icon, so the watch showed UNKNOWN. #59's
investigation found each app draws a fixed set of turn drawables whose resource names survive the
release builds.

**App:**
- **`notification/icon/`:**
  - `IconMatcher` (pure): alpha masks at 32×32, mean absolute difference, best maneuver against best
    *other* maneuver. It needs a distance ≤ 24 and a margin ≥ 8; otherwise NoMatch, which stays
    UNKNOWN.
  - `AppIconReferences`: renders the app's own drawables by name through `createPackageContext`,
    cached per package, version, density and candidate set.
  - `IconCandidates`: the drawable → maneuver table comes from the rules, from `maneuverMap`
    extractors on the new field `iconDrawable`. A package without such a rule has its icon never
    read.
  - `RuleDrivenLargeIconRecognizer`: ties these together.
- **Snapshot:** new fields `iconDrawable` (the drawable name, readable by rules) and `iconMatch`
  (debug diagnostic). Snapshots are stored as JSON, so no migration. Built on the serial processing
  queue, not the main thread.
- **REQ-SEC-003 amended:** the large icon may be read transiently, only for packages whose rules map
  icons, only to compare it with the app's own drawables. Only the drawable name and a diagnostic
  are kept; the image is never stored, serialized, exported or sent. `Database.md` and
  `PRIVACY_REVIEW.md` updated, manifest refreshed.

**Rules:**
- `comaps/any.json` and `organic-maps/any.json`: the 13 `ic_turn_*` / `ic_exit_highway_*`
  drawables map to maneuvers (highway exits are slight turns), with UNKNOWN as the default.
- New `google-maps/any.json` (no locales): `google-maps-icon-step`, priority 35, for a bare-distance
  title plus a matched icon. It maps the 64 `maneuver_*` drawables (roundabout exits → ROUNDABOUT,
  destination → ARRIVE, forks / keeps / merges → slight turns). It ranks below every text rule.
- **Fixtures:** 10 CoMaps, 4 Organic Maps, 7 Google Maps (classic card in en / zh-TW / de, text beats
  icon, no icon → no match, the ProgressStyle card unaffected). The workbench needed no change (it
  reads any field); the Kotlin regression tests gained the field, and Google Maps loads `any.json`.

**Verified on the route-capture emulator** with the debug build and its debug history:
- **CoMaps, London, 420 and 560 dpi:** 369 cards, every one matched correctly (left 1.1–1.4,
  arrival 0.5–4.4, roundabout 2.2–2.4; next maneuver 41 or more).
- **Google Maps:** right / left / arrival / departure / roundabout exit matched what the card's text
  says (distance 2.8–6.6, next maneuver 25 or more).
- **Cost:** median 0.8 ms per notification, at most 5 ms. The first one per app version renders the
  references (about 320 ms for Google Maps' 64, on the emulator, off the main thread).

**Not verified:** Google Maps' classic card itself; the emulator only produces the ProgressStyle
card. Its icon is very likely the same; a real log's `iconMatch` will confirm it.

**Tests:** `IconMatcherTest` (9), `IconCandidatesTest` (4), `NotificationSnapshotFactoryTest` (+5),
the four rule regression tests, the workbench regression, `./scripts/test-all.sh`.

## Route-capture milestone 3: OsmAnd, Organic Maps, CoMaps (#55) (2026-10-05)

**Harness (tools only, no app change, no release):**
- **OsmAnd driver:** region maps downloaded from download.osmand.net, cached on the host and
  pushed; only the current city's map is kept. Navigation uses the `google.navigation` intent after
  `osmand.api://stop_navigation` (OsmAnd's own `navigate` URL did nothing).
- **Organic Maps / CoMaps drivers:** `om://` / `cm://route?…`. Maps come through the app itself:
  the world overview map, then the region a route request offers. A running app ignores the URL,
  so it's sent to a stopped app. Only the current city's maps are kept.
- **Buttons by resource id** (route-preview Start, the dialog's positive button), so every
  language works.
- **Robustness:**
  - wait for the first instruction, with one retry;
  - scenarios that never start, or capture only status cards, count as failed;
  - first-run taps stop once navigation runs (a stale preview button ended navigation);
  - `run.json` saved after each scenario;
  - a dead emulator stops the plan but keeps the report;
  - a failed warm-up no longer ends the run.
- **Report:** unmatched cards that a `matched: false` fixture already pins are "left unshown on
  purpose", also re-checked on the issue's stored state at publish.
- **Plans:** `osmand-m3`, `organic-maps-m3`, `comaps-m3`: 6 languages × car / bike / foot in a city
  of each language.

**Results:**

| App | Scenarios run | Cards | Recognised | Outcome |
|---|---|---|---|---|
| OsmAnd | 18/18 | about 600 | every direction card | Only `0 m • ` unmatched, deliberately (fixture), so #71 closed |
| Organic Maps | 14/18 | 2,747 | 2,747 | Nothing to file |
| CoMaps | 16/18 | 2,819 | 2,819 | Nothing to file |

Organic Maps and CoMaps cards are a distance and a road with no words, so language doesn't matter.

**Known limits:**
- After about 1.5 h of Organic Maps the emulator's system services crash, so long plans run one
  language per invocation.
- Paris on foot fails at times in all three apps.
- Amsterdam in Organic Maps crashed the emulator.
- OsmAnd seems to ignore the intent's travel mode (its instruction strings are the same per
  profile).

**Verified.** The harness unit tests (25) and `./scripts/test-all.sh`.

## Route-capture milestone 2 and its findings (#55, #69) (2026-10-04)

**Harness:**
- `scenarios/google-maps-m2.json`: Google Maps × car / bike / foot × en-GB (London), fr-FR (Paris),
  nl-NL (Amsterdam), de-DE (Berlin), it-IT (Milan), es-ES (Madrid), with six new routes and cached
  tracks.
- Per-scenario `maxSeconds`, `--only REGEX`, and a warm-up that starts every travel mode: a first
  bike route has its own dialog, which in French made the Paris bike scenario fail.
- The status-card pattern is read from `ManeuverHeuristic.kt`, like the word list.

**Rule and app fixes for #69,** from the milestone-2 captures:
- **Generator:**
  - nl: "Scherpe bocht" (sharp), "draait iets naar links" (slight), "Fiets/Loop/Rijd …", "Weg
    vervolgen" (continue);
  - fr: "Prendre la direction de", "Aller vers", "Continuer sur";
  - de: "(Auf …) nach Südosten / Nordwesten";
  - es: "Cruza por el paso de peatones";
  - it: "A Largo Cairoli, prendi la 1ª uscita" (roundabout).
- **Destination-approach fallback** in every generated language: the place-name step was seen in
  English, Spanish and Italian.
- **Distance unit "pi" (pieds):** Google Maps in French with imperial units, in the Kotlin parser
  (search and strip) and the workbench mirror.
- **`ManeuverHeuristic` status cards:** captured "Calcul du nouvel itinéraire…", "Rielaborazione
  percorso...", "Waiting for location...", plus the other languages' rerouting texts (synthetic).
  They count as "not a direction", in Debug history as in the harness.
- **16 capture fixtures.** `GoogleMapsRulesRegressionTest`'s arrive ordering now allows the lower
  approach fallback, and checks that it's the lowest.

**Result:** all 18 scenarios run (5 needed a rerun after the warm-up fix). One card is left in #69,
a title that's only the place name ("Castello Sforzesco", no distance). It's left alone on purpose:
matching it would make any title without a turn word an arrival.

**Verified.** Workbench regression (Google Maps 148/148), the Kotlin parser / rule / heuristic tests,
the harness unit tests (21), `./scripts/test-all.sh`.

## Google Maps Portuguese and Polish, destination-approach card (#66) (2026-10-04)

Everything here comes from the route-capture harness's first findings (#55, #66).

- **`google-maps/pt.json` and `pl.json`** (12 rules each), from `gen_localized_google_maps.py`.
  - Captured: turns ("Vire à esquerda na", "Skręć w prawo w"), continue ("Continue para",
    "Kontynuuj wzdłuż"), head ("Siga em direção à", "Kieruj się w stronę"), and slight ("Curva
    suave à direita", "Skręć łagodnie w prawo").
  - Roundabout, U-turn, sharp, keep and arrive follow Google's usual wording and are synthetic.
  - The generator gained `RAW:` patterns for words that start or end with a non-ASCII letter (the
    JVM's `\b` is ASCII-only), per-language ruleset dates, and no longer regenerates when given
    an argument.
- **`google-maps-destination-approach-en`** (priority 30, English only): near the destination,
  Google Maps shows the place name as the step (`90 m · tipi! Cinquantenaire - …`). It maps to
  ARRIVE with the distance. It's a fallback, so the harness report lists every card it matched
  for review.
- **Release workflow:** `tools/**` and `scripts/test-all.sh` are in `paths-ignore`, so a
  tools-only merge doesn't release.
- **Re-evaluated harness runs:** pt-BR + pl-PL 210/210 (was 0/210), en-US 199/200 (the remaining
  card is "Rerouting…", not a direction). #66 is cleared.

**Verified.** Workbench regression (Google Maps 132/132), `GoogleMapsRulesRegressionTest` (now
loads pt and pl), the harness unit tests (21), `./scripts/test-all.sh`.

## Route-capture regression harness, phase 1 (#55) (2026-10-04)

`tools/route-capture/` (see its README) drives navigation apps along synthetic routes in an emulator,
records their notifications, checks them with the rule-workbench engine, and with `--publish`
creates or updates one GitHub issue per app (label `route-capture`) with the missed card shapes.

- **Host:** from WSL, the Android 17 Play emulator runs on Windows (WHPX) and is driven with
  `adb.exe`; native Linux with KVM uses the local SDK (untested). `routecap.py setup` installs the
  SDK tools, emulator and image and creates `PebbleNTN_Capture_API_37`; it is idempotent and stops
  adb before SDK installs, since a running adb server locks `adb.exe`.
- **Apps:** a Google Maps driver (`google.navigation:` intent, first-run dialogs tapped by text in
  an English warm-up). Installers exist for OsmAnd (F-Droid), Organic Maps (GitHub) and CoMaps
  (Codeberg); their drivers are phase 3.
- **Routes:** `brussels-centre` (car / bike / foot), with tracks from routing.openstreetmap.de
  cached in the repo. GPS is fed at 1 Hz at the mode's speed, and `dumpsys notification` is read
  each second.
- **Language:** Google Maps 26.x ignores per-app languages, so the harness sets the **system**
  language without root. `device/SetSystemLocale` runs via `app_process` as the shell user, with
  the `WRITE_SETTINGS` app-op allowed and an explicit `com.android.shell` attribution, and the
  result is checked with `am get-config`.
- **Report:**
  - unrecognised cards are grouped by shape (numbers and road names abstracted);
  - only cards that look like directions by the app's own `ManeuverHeuristic` count (the word list
    is read from the Kotlin source);
  - failed scenarios (language not applied, nothing captured) are left out.
- **Issue:** the state is merged per scenario across runs and hidden in the issue body, so plans
  never erase each other's findings.
- **Runs:**
  - English car route: 196/200 recognised on Google Maps 26.14. Google Maps posted the
    **ProgressStyle** card, after manual tests had only shown the classic card.
  - New finding: the destination-approach card `90 m · <place name>` has no rule.
  - Portuguese and Polish samples: 0/210 recognised, 15 shapes, now in #66.
- **Tests:** 20 unit tests, in `scripts/test-all.sh`.

## Google Maps walking "Take the pedestrian crossing" (#56) (2026-10-04)

- **New rules:** `google-maps-take-the-en` (priority 55) and its classic-layout twin
  `-distance-title-en` (56). Walking steps "Take the pedestrian crossing" are captured; the same
  family (crosswalk, zebra crossing, stairs/steps, footbridge, underpass, lift/elevator, escalator)
  is synthetic. They map to STRAIGHT, with the distance, the road line without the distance, and the
  ETA from `Arrive HH:MM`. Ruleset `google-maps-en-2026.10.4`.
- **Placement:** just above "continue", below every turn, keep, lane and roundabout rule. Fixtures
  guard that "take the 2nd exit" stays a roundabout, and "…, then turn left" stays a left turn.
- **Paris log replay:** all 20 distinct unrecognised titles now match (19 by this rule, 1 by #51).

**Verified.** Workbench regression (Google Maps 110/110), `GoogleMapsRulesRegressionTest`,
`./scripts/test-all.sh`.

## Alternative builds of CoMaps, Organic Maps and OsmAnd detected (#54) (2026-10-04)

The trigger was user feedback: "PebbleNTN detects CoMaps if it is installed via the Play Store, but
not from GitHub or F-Droid." The direct-download builds use other package names; the audit is in
#54.

- **New package names**, added to the catalog, every ruleset of the app, and the manifest's
  `<queries>`:
  - CoMaps: `app.comaps` (Codeberg/GitHub release and the IzzyOnDroid repo; checked with `aapt2`
    on the release APK) and `app.comaps.huawei`.
  - Organic Maps: `app.organicmaps.web` (GitHub release; checked with `aapt2`).
  - OsmAnd: `net.osmand.dev` (OsmAnd Nightly) and `net.osmand.huawei`.
- **Drift guard** `NavigationAppCatalogTest.everyBundledRuleCoversExactlyItsAppsPackages`: every
  rule in `rules/bundled/<appId>/` must list exactly that app's catalog packages. It's verified to
  fail when a package is left out of one ruleset. `scripts/validate_catalog.py` already checked the
  catalog against the manifest.
- Fixtures: one per new package; the catalog test locks the package → app mapping.

**Verified.** Catalog validation (25 packages in `<queries>`); workbench regression (CoMaps 11/11,
Organic Maps 8/8, OsmAnd 184/184); the catalog and rule tests; `./scripts/test-all.sh`.

## CoMaps/Organic Maps road line (#57) and OsmAnd rules for fr, es, nl, pt, pl, zh (2026-10-04)

- **#57:** `comaps-navigation-step` and `organic-maps-navigation-step` take the road line from `text`
  only, so a distance-only card (`50 m`) no longer shows the distance twice. A new `noPrimaryText`
  fixture expectation asserts this in the workbench and in the Kotlin CoMaps / Organic Maps tests.
  This ships in the release after #58, so a user with an unchanged copy of the CoMaps rule
  (fingerprinted at startup in v0.0.50) now gets the "official rule updated" notice.
- **OsmAnd:** six new rulesets generated from OsmAnd's own instruction strings, like German (#61).
  - French, Spanish, Dutch, Polish.
  - Portuguese covers pt and pt-BR.
  - One Chinese ruleset covers zh-rTW and zh-rCN, with no locales, because OsmAnd's own language
    can differ from the phone's. zh-rTW reuses the sharp-turn text for slight turns, so those show
    as sharp.
- **Fixtures:** 129 new ones (16 instruction keys × 8 string files, plus Chinese on an English
  phone). All pass in the workbench and in `OsmandRulesRegressionTest` on the JVM. The test loads
  nine languages, and groups its arrive-last check by the id's language suffix.
- **Regex portability:** `\b` is used only next to ASCII letters. The JVM's `\b` and `(?i)` are
  ASCII-only, while Android ICU and Python are Unicode-aware.

**Verified.** Workbench regression (Google Maps 104/104, CoMaps 9/9, Organic Maps 7/7, OsmAnd
182/182), the Kotlin rule regression tests, `./scripts/test-all.sh`.

## OsmAnd German rules from a shared contribution; OsmAnd rules cross-checked with its strings (#61) (2026-10-04)

- **Source of truth:** OsmAnd's notification shows its own instruction strings verbatim (the English
  capture `200 m • Turn right and go` is `route_tr`). So every rule was checked against OsmAnd's
  `res/values{,-de,-it}/strings.xml`: 16 keys (turns, sharp, slight, keep, head, U-turn, three
  roundabout forms, roundabout+keep, arrival), each prefixed with a distance and run through the
  rules.
- **German (`osmand/de.json`, new, 12 rules):** adopted from a user's shared rules (rules-only
  export, app 0.0.40). Their ids are kept, so #58 offers them removal of their copies. Changes:
  - ARRIVE gains `angekommen` and moves to the bottom (40);
  - the roundabout also matches a number followed by "Ausfahrt";
  - the road line strips the distance;
  - `locales: ["de"]`, no subText copy, and separate keep rules.

  Result: 16/16.
- **Italian:** 10/16 → 16/16. Sharp turns (`Svolta stretto a …`) used to fall through to STRAIGHT;
  roundabouts gain `Rotatoria` and the short `uscita` forms.
- **English:** 10/16 → 16/16. Adds `Turn sharply …`, `Head`, and the short `Take 2 exit` forms.
- **Roundabout patterns** need a number before exit / Ausfahrt / uscita (or after "Prendi
  l'uscita"), so a motorway "Take exit 23" stays a keep, not a roundabout (fixture guard).
- Fixtures: 28 new, all synthetic. `OsmandRulesRegressionTest` loads `de`.

**Verified.** Workbench regression (OsmAnd 53/53, Google Maps 104/104), OsmAnd regression test,
`./scripts/test-all.sh`.

## User rules that override official rules (#58; REQ-ANDROID-016) (2026-10-04)

The trigger was a shared log: an unchanged copy of the official CoMaps rule (made with "Copy to my
rules") would have kept the user on the old rule indefinitely, because user rules always win.

- **Data (Room v5 → v6):** `user_rule` gets two columns.
  - `sourceRuleHash`: the official rule's fingerprint when copied (SHA-256 of the canonical rule,
    ignoring `enabled`).
  - `dismissedOfficialHash`: records "Keep mine".
  - `cloneToUser` records the fingerprint, and edits keep it. At startup,
    `backfillSourceHashes` fingerprints older copies that still equal their official rule, so this
    user's CoMaps copy will be flagged once #57 changes the official rule. **Ship #57 in a later
    release than this**, otherwise the backfill records the already-changed version.
- **`RuleOverrides` (pure):** per enabled user rule, one of: IDENTICAL, EDITED, OFFICIAL_UPDATED
  (unchanged copy), OFFICIAL_UPDATED_EDITED, DIFFERS (older copy without fingerprint) or TAKES_OVER
  (not a copy, but matches recent captures, the last 200, that an official rule would handle).
  A rule needs attention when the official rule is newer and "Keep mine" wasn't chosen for that
  version.
- **UI:**
  - a dashboard card and a Rules banner ("Official rules were updated…") when any rule needs
    attention;
  - a label on each overriding user rule;
  - a review screen with Use the official rule, Keep mine (only for newer official rules), Compare,
    and Revert all overlapping rules;
  - a compare screen that highlights differing lines, with both sides canonicalised.
- **Reverting** removes only the overlapping user rules, and first asks "Share your rules first?"
  (Share first, which opens the rules-only share flow; Revert without sharing; Cancel).
- **Sharing message:** "Send your rules to the developers to review and merge into the official rules
  in a future version. Nothing is lost: once your rule is official, the app offers to remove your
  copy." It appears on the Rules screen and in the review.
- **Tests:** `RuleOverridesTest` (9), `UserRuleRepositoryTest` (+3), migration 5→6, and
  `RuleReviewScreenTest` (3). The last is the first Robolectric Compose test, which added
  `ui-test-junit4` to `testImplementation`.

**Verified.** All 338 unit tests. On the emulator, with an outdated CoMaps copy planted in the
database: the dashboard card, the Rules banner and label, the review, compare (only the changed
line highlighted), and the share-first dialog. "Revert without sharing" removed only the CoMaps
copy; an unrelated user rule stayed. `./scripts/test-all.sh`.

## Google Maps walking "Walk towards", and "Rerouting" not counted as missing (#51) (2026-10-03)

From a shared en-GB walking log: 63 of its 65 unrecognised cards were walking's "head towards" step.

- **`google-maps-continue-en` and `-continue-distance-title-en`** now accept `walk` beside
  `continue|head|go|proceed`. "Walk towards ‹street›" / "Walk east on ‹street›" → STRAIGHT, with no
  distance (the title has none) and the ETA from "Arrive HH:MM". "Walk 7 min (500 m)" stays on
  `google-maps-walk-overview-en`, because "walk" must be followed by towards/on/a direction. Ruleset
  `google-maps-en-2026.10.3`.
- **`ManeuverHeuristic`:** a card starting with "Rerouting" / "Recalculating" is not a direction.
  Its blank "Arrive " line made it count towards the "Help add app support" prompt.
- Fixtures: 3 captures with placeholder street names (walk towards, walk east on, rerouting).
- **Not in this change:** the localized rulesets' walking verbs (French "Marchez vers…" and others)
  need captures first.
- **Checked against the log:** the "180 m · Turn right…" road lines in it predate the phone's update
  to the #26 fix. Today's rules strip all 51 distinct titles.

**Verified.** Workbench regression (Google Maps 104/104); `ManeuverHeuristicTest`;
`./scripts/test-all.sh`.

## Watch: "ETA at" / "ETA in" labels, About screen with install QR (#13, #14, #48) (2026-10-02)

- **ETA label (#13, REQ-WATCH-014):**
  - New setting "ETA label". Its choices show the style itself: "ETA at / ETA in" (default) or
    "ETA / IN". There are no "old"/"new" names.
  - On 144-wide screens, "ETA at 13:00" doesn't fit beside a 24-hour clock, so the label is stacked
    on two lines ("ETA" over "at"). The compact label is used only if even that doesn't fit, which
    happens with a long arrival string like "5:45 PM" (which was already tight before).
  - The label texts are in `eta_text.c` (`eta_label`, `eta_label_lines`) and are host-tested.
- **About (#48, REQ-WATCH-020) with the install QR (#14):**
  - A last settings row "About", whose subtitle is the version.
  - It opens a black-on-white scrolling screen with: version, protocol, phone status (from the pure
    unit `about_text.c`), "Install phone app" with the existing connection-hint QR, and the link
    as text.
  - It adds no new image. The install QR is reused rather than adding an F-Droid one: the
    releases page links to F-Droid, and a second QR wouldn't fit the small screens.
- The settings rows moved: ETA label is 6 and About is 10. `capture_screenshots.py` follows, with
  new compact-label and About shots; the screenshots were regenerated.

**Verified.** Watchapp unit tests; `pebble build` for all platforms. On the basalt, chalk, emery and
diorite emulators: both labels in both ETA modes, the two-line label on 144-wide screens, the
"5:45 PM" fallback, the settings rows, and the About screen top to bottom (round insets on chalk).
`./scripts/test-all.sh`.

## Launcher subtitle on the watch (#15; REQ-WATCH-019) (2026-10-01)

- When the watchapp closes it sets its **app glance**, the subtitle under its name in the launcher.
  - **During a route:** `In 0:24 · ETA 13:24`. The countdown (`time_until`) is kept current by the
    launcher, and the slice expires at the arrival time.
  - **Otherwise / afterwards:** the hint `Navigate on phone`.
- `s_navigating` is set by each navigation update and cleared by NAVIGATION_STOPPED and
  NO_ACTIVE_NAVIGATION.
- The text is in the pure unit `glance_text.c`, host-tested in `tests/test_glance_text.c`. It drops
  `{ } \` from the phone's text and gives the hint rather than a cut-off template.
- Only the watchapp can set a glance (PebbleKit can't), so this needs a watchapp store release.
  Aplite has no glances; the code compiles out there.
- **Why not the issue's original "Pebble Notification To Navigation":** about 18 characters fit
  (basalt cuts it to "Pebble Notificatio…", and only emery scrolls the highlighted row).

**Verified.** Watchapp unit tests; `pebble build` for all platforms. On the basalt and emery
emulators: the countdown after leaving the app mid-route, ticking from 0:24 to 0:23; the hint after
the arrival time passed; the hint after navigation stopped. `./scripts/test-all.sh`.

## Temporary feedback campaign (#29; REQ-ANDROID-015) (2026-10-01)

- A **"Help shape PebbleNTN"** card on the dashboard: Report a bug, Request a feature, Suggest a name,
  Send by email; **Not now** (hidden for 14 days) and **Don't show again**.
- **When it shows** (`FeedbackCampaign.isVisible`, pure and tested): after the app has been used for
  navigation (a navigation notification was seen), up to and including the end date (campaign
  `feedback-2026q4`, until 2026-12-31), and unless dismissed or snoozed. Choices are stored per
  campaign id (`FeedbackCampaignRepository`), so a later campaign with a new id shows again.
- **Where it leads:** new GitHub issue forms (`.github/ISSUE_TEMPLATE/bug_report.yml`,
  `feature_request.yml`), pre-filled with only the app and Android versions; name ideas go to
  Discussion #45 ("Name proposals for PebbleNTN", created for this), also linked from the issue
  chooser; email opens a draft to the maintainers' address. Nothing is sent automatically, there's
  no new permission, and no notification content is included.

**Verified.** `FeedbackCampaignTest` (4); all 321 unit tests; `./scripts/test-all.sh`. On the
emulator: the card shown after use, Report a bug opening the GitHub form, and Not now hiding it
(still hidden after a restart).

## Traditional Chinese (zh-TW) Google Maps, and Chinese distance units (#17) (2026-10-01)

From the zh-TW log attached to #17: Google Maps in Chinese on a phone set to English.

- **Distance parser** (Kotlin and Python, in lockstep): 公尺 / 米 (metres) and 公里 / 千米
  (kilometres). They're a separate alternative without `\b`, which means nothing after a CJK
  character. "米蘭路" (a road name) is still not a distance.
- **`google-maps/zh.json`** (12 rules, same priority ladder as English). Captured: "前往<road>"
  (head toward → STRAIGHT), with the distance as "0 公尺" in the title, or no title at all. The
  other phrasings (右轉/左轉, 靠右/靠左, 稍微右轉, 急右轉, 迴轉, 圓環, 抵達) follow Google Maps'
  Traditional Chinese wording and are marked for validation.
  - **No locales on purpose:** rules are picked by the phone's language, and this user's phone was in
    English. Chinese phrases can't collide with other languages. (The Rules screen therefore lists
    them under "All languages".)
  - **Distance from the title only:** without a title, combinedText would pick the trip total from
    the ETA line ("6 分鐘 · 1.9 公里 · 預計到達時間：13:24").
  - **ARRIVE uses 抵達, never 到達:** "預計到達時間" (expected arrival time) is on every card.
- Fixtures: 4 captures (run with locale en-US, as in the log) and 5 synthetic.

**Left open:** two English-format cards with only a road name ("160 m" / "成功二路"); no
maneuver word.

**Verified.** Parser test; regression (Google Maps 101/101); all 317 unit tests;
`./scripts/test-all.sh`. Replaying the log, every Chinese navigation card matches (16).

## Italian: OsmAnd ruleset and Google Maps "procedi" (#16) (2026-10-01)

From the Italian diagnostics log attached to #16 (v0.0.25, it-IT):

- **OsmAnd Italian ruleset** (`rules/bundled/osmand/it.json`, mirroring en). Captured:
  "Tieni la sinistra e prosegui" (keep left → SLIGHT_LEFT, 25), "Avanti" (STRAIGHT, 7), "Svolta
  leggermente a destra e prosegui su" (SLIGHT_RIGHT, 2). The other phrasings (turns, sharp, u-turn,
  roundabout, arrive) follow OsmAnd's Italian wording and are marked for validation. The keep and turn
  rules rank above "continue", since their phrasings end in "e prosegui"; arrive ranks lowest.
- **Google Maps Italian:** "procedi" added to the continue words (`gen_localized_google_maps.py`):
  "Procedi verso Via …", "Procedi in direzione nordovest su …".
- The OsmAnd Kotlin regression loads every OsmAnd language, and the arrive-ranks-lowest check is per
  language. Fixtures: 10 OsmAnd Italian, 2 Google Maps Italian.

**Left open, deliberately:** 39 Google Maps cards "<distance> · Località Acquasanta, 8", a
destination address with no maneuver word. Mapping them (e.g. to ARRIVE) from one log would be a
guess; it needs more captures.

**Verified.** Regression (Google Maps 92/92, OsmAnd 25/25); all 316 unit tests;
`./scripts/test-all.sh`. Replaying the log: all OsmAnd turn updates now match (34), and so do all
"Procedi" cards.

## Street line without the leading distance (#26; REQ-RULE-017) (2026-10-01)

Google Maps' current layout puts the distance before the instruction in the title ("70 m · Slight
left onto N155"), and OsmAnd does the same ("200 m • Turn right and go"). The rules took the whole
title as the street line, so the watch showed the distance twice.

- `FirstNonEmptyExtractor.stripLeadingDistance` drops a leading "<number> <unit>" followed by `·`, `•`
  or `|` (`DistanceParser.stripLeadingDistance`); an empty result falls through to the next field.
  The Python workbench mirrors it. A bare "50 m", or a road such as "5 m Street", is kept.
- Turned on for every title-first street line: Google Maps en (hand-written) and de/es/fr/it/nl
  (`gen_localized_google_maps.py`, which reproduces the committed files exactly), plus OsmAnd en.
  Ruleset versions bumped to 2026.10.1.
- Fixtures pin `primaryText` for layout A (en, km, Italian, a numbered road name) and OsmAnd; the
  OsmAnd Kotlin regression test now checks `primaryText` too.

**Verified.** `StripLeadingDistanceTest` (3); regression (Google Maps 90/90, OsmAnd 15/15); all 316
unit tests; `./scripts/test-all.sh`. Replaying the Belgian (483) and Italian (257) logs, no street
line starts with a distance any more.

## #28 leftovers, part 2: watch status, app icons and languages, monochrome theme (2026-10-01)

- **Watch status on the dashboard** (Status → Watch): "<name> connected", "Not connected", or "The
  Pebble app isn't installed". `WatchTransport.watchLink()` (default `Unknown` for fakes);
  `PebbleWatchTransport` maps the selected companion and its connected-watch content provider
  (queried on `Dispatchers.IO`, as it's `@WorkerThread`) through `WatchLink.from`, re-emitting on
  changes.
- **Navigation apps:** installed apps show their launcher icon, and apps with rules list the
  languages their official rules cover ("Directions in German, English, …"); rules for every
  language say "Turn-by-turn directions".
- **Pebble monochrome theme** (spec/400-ui "a Pebble monochrome theme available"): an opt-in toggle
  under Appearance (`AppearanceRepository`, off by default). Black and white light/dark schemes,
  keeping error red for destructive actions.

**Verified.** `WatchLinkTest` (3), `AppearanceRepositoryTest` (2); all 313 unit tests;
`./scripts/test-all.sh`. Emulator: the Watch line, the monochrome theme in light and dark, and
navigation apps with icons and languages.

With this, every item of #28 is done.

## #28 leftovers, part 1: undo, share one event, maneuver icons, rules per app (2026-10-01)

- **Undo after deleting a user rule:** the confirmation stays; afterwards a "Rule deleted · Undo"
  snackbar puts the rule back exactly (`UserRuleRepository.restore`, including its disabled state
  and source rule).
- **Share this event** (event detail) opens the share screen for just that event
  (`DiagnosticExporter.buildCapped(onlyEventId)`), with the same modes, privacy note and review.
- **Maneuver icons** in debug history rows: the watch's own classic glyphs, generated by
  `gen_maneuver_bitmaps.py` as tintable alpha-mask drawables (`res/drawable-nodpi/ic_maneuver_*`);
  the watch PNGs are unchanged.
- **View its rules** under each installed navigation app with rules opens Rules pre-filtered on
  that app (`rules?app=`).
- The share summary count is a plural ("1 event").

**Verified.** New tests: restore (UserRuleRepositoryTest), undo (RulesViewModelTest), a single-event
export (DiagnosticExporterTest), a distinct drawable per maneuver (DisplayLabelsTest); all 308 unit
tests; `./scripts/test-all.sh`. Emulator: icons in history, undo snackbar restoring the rule, View
its rules opening on Google Maps, and Share this event with 1 event.

## Rule authors: create from a capture, better preview, share your rules (#28) (2026-10-01)

- **Create rule from this notification** (event detail) opens the editor with a valid starting
  rule (`RuleTemplates.fromCapture`): the app's package, a condition on the title with the leading
  distance stripped (including Google Maps' non-breaking space, a bug the test caught), and the
  maneuver the watch showed, or UNKNOWN.
- **Editor preview** against a capture the author picks (the 20 most recent), showing every watch
  element, "doesn't match", or the validation errors, instead of just the maneuver name.
- **Unsaved changes:** leaving the editor with changes (back button or arrow) asks "Discard your
  changes?".
- **Share your rules** (Your rules tab) opens the share screen with *Rules only* preselected
  (`share-diagnostics?mode=RULES_ONLY`), so custom rules are reviewed and emailed like logs.
- **Race fixed** (found on the emulator): the share screen's first full build could finish after a
  mode chosen right away and switch it back to full. A newer build now cancels the older one;
  `ShareDiagnosticsViewModelTest.aModeChosenRightAwayIsNotOverwrittenByTheFirstBuild`.
- #28's watch preview item was removed at the user's request.

**Verified.** `RuleTemplatesTest` (3), `RulesViewModelTest` (+2: preview against the chosen capture,
create from capture), the share race test; all 304 unit tests; `./scripts/test-all.sh`. On the
emulator: create from a capture, preview against the preselected capture, the discard dialog,
save, the rule under Your rules, and Share your rules opening in Rules only.

## New users: setup checklist and all supported apps (#28) (2026-10-01)

- **Setup checklist** ("Get started" card on the dashboard until every step is done): notification
  access, the watchapp, and a first navigation notification (`SetupProgress`, tested). The
  **watchapp step ticks itself**: PebbleKit can't list a watch's apps, so
  `WatchappPresenceRepository` records proof instead: `WatchListenerService.onAppOpened` or any
  message from our UUID, or a delivered send (`NavigationController.onWatchappReached`). It's
  stored so it survives restarts. "Get the watchapp" opens the store listing; "I've installed it"
  covers a watchapp that hasn't been opened yet. An uninstall can't be detected.
- **Onboarding** lists what's needed (access, the watchapp, navigation), per spec/400-ui's
  "Pebble/watchapp setup guidance".
- **Navigation apps** shows *Installed* (toggles) and *Also supported* (every other catalog app,
  with directions first, each linking to its store page). The debug fixture app is never offered.
  The capture-only label now reads "Captures only: no directions yet".
- **Catalog fix:** `hasOfficialRules` was still false for OsmAnd, Organic Maps and CoMaps, although
  bundled rules exist, so the app labelled them capture-only. Corrected, and
  `NavigationAppCatalogTest.captureOnlyMatchesTheBundledRules` now keeps the flag in step with the
  bundled rules.

**Verified.** `WatchappPresenceRepositoryTest` (3), `SetupProgressTest` (2), a controller test that
only a delivered send counts, the catalog consistency test; all 298 unit tests;
`./scripts/test-all.sh`. On the emulator from cleared app data: the onboarding steps, the
checklist, "I've installed it" ticking step 2, a first notification completing it (card gone), and
Installed / Also supported.

## Small UI fixes: last notification, theme, accessibility pass (#28) (2026-10-01)

- **Last navigation notification survives restarts.** `LastEligibleNotificationStore` is seeded at
  startup from the newest posted event in the debug history (`seed` never replaces a newer live
  value). Tested in `LastEligibleNotificationStoreTest` (3).
- **Theme: system dynamic colours only.** On Android 12+ (minSdk 31) the orange Pebble accent never
  appeared, and the user chose to drop it. `PebbleNtnTheme` now uses the dynamic light/dark schemes
  unconditionally. The optional "Pebble monochrome theme" in spec/400-ui was never implemented and
  remains a gap.
- **Accessibility pass** on every reworked screen at 200 % font scale, with a UI-tree scan for
  tappable elements that have no label anywhere inside them. Fixed:
  - Navigation apps: the switches had no TalkBack label and tapping the name did nothing. The whole
    row is now `toggleable` (Role.Switch).
  - Rule detail: "Copy JSON" was squeezed into a vertical strip next to "Clone"; the buttons now
    wrap (`FlowRow`).
  - Debug history: the app name was squeezed between the time and the badge; it now has its own line.
  - The "Manage navigation apps" title clipped at large sizes; it's now "Navigation apps", matching
    the dashboard row.

  After the fixes, every screen scans clean (0 unlabelled tappable elements) and reads correctly at 200 %.

## Debug history grouped and filtered; one share screen (#28, part E) (2026-09-30)

- **Debug history** (`DebugHistoryFilter`, pure and tested): status chips (All · Recognised ·
  Not recognised · Not a direction) and app chips; events grouped by local day under sticky
  headers ("Today · 3 events"), with the time on each row; a coloured status badge (or
  "Navigation ended"); unrecognised rows show the notification title. *Share diagnostics* and
  *Delete all* (confirmed) moved into the ⋮ menu.
- **One share screen.** The Export dialog (rules only / privacy-safe / full, through the
  Sharesheet) and the *Help add app support* screen (redacted / full, by email) overlapped. Both
  entry points now open **Share diagnostics**: the three modes (REQ-DEBUG-005; full preselected per
  REQ-DEBUG-011), the privacy explanation before anything is shared (REQ-DEBUG-007; not shown for
  rules only), a review of the exact payload, and **Share via email** or **Share with another app**
  (Android Sharesheet, REQ-DEBUG-006). Both send the reviewed payload. Rules-only now works even
  with no captured events. The old export-dialog strings are removed.

**Verified.** `DebugHistoryFilterTest` (4: day grouping across midnight, status filters, app plus
status, app order), `ShareDiagnosticsViewModelTest` (3, now including rules only); all 288 unit
tests; `./scripts/test-all.sh`. On the emulator, with events seeded over two days: grouping,
badges, both filters, the menu, all three share modes, and the Sharesheet opening with
`pebblentn-rules.json`.

## Rules screen: filters, search, collapsible sections, rule detail (#28, part D) (2026-09-30)

The Official tab was one long list (105 rules across apps and six languages). Every rule repeated
its package name and had *View* and *Clone* buttons, and viewing a rule opened a JSON dialog.

- **Filters and search** (`RuleFilter`, pure and tested): app chips, language chips, and a search
  over rule ids, maintainer comments and condition values. It **starts on the phone's language**
  when rules exist for it. Rules for every language (e.g. CoMaps) always stay visible.
- **Collapsible app → language sections** with rule counts; headers have expand/collapse labels
  for TalkBack.
- **Simpler rows:** rule id plus what it shows ("Slight left · priority 160"), or "Maneuver read
  from the notification". The whole row opens the rule.
- **Full-screen rule detail** (`OfficialRuleScreen`) instead of the dialog: plain-language
  conditions ("Title matches the pattern …"), what it shows on the watch, app, languages,
  priority, the maintainer's note, the JSON on demand, and **Copy JSON** / **Clone to your rules**
  (with a snackbar).
- A precedence line ("Your rules take precedence…") and a helpful empty state under *Your rules*.
- **Fixed along the way:** language labels were hard-coded English strings in `RulesViewModel`
  (AGENTS.md rule 16). The UI now builds them from system language names (translated
  automatically), with "All languages" as a resource.

**Verified.** `RuleFilterTest` (7); all 283 unit tests; `./scripts/test-all.sh`. On the emulator:
the default English filter, German, search "lane" (4 rules), the Google Maps filter, rule detail
with JSON, clone plus snackbar, and the clone under *Your rules*.

## Event detail reordered (#28, part C) (2026-09-30)

The event detail used to show the parsed watch elements first, then the full rule trace (one row
per rule, 25+ on a Google Maps event), and the actual notification at the very bottom. It now
reads top to bottom:

1. **Notification:** app name, time, title, text, subtext, big text (only the fields present).
2. **What the watch showed:** every watch element, even when empty.
3. **Why:** the deciding rules (the match, and any rule that errored, in red), with the rules
   that simply didn't apply collapsed behind "Show N other rules checked". `TraceSummary` does the
   split. Layers and outcomes are readable ("Official rule · Didn't match"; `DisplayLabels`).
4. **Technical details** (collapsed): package, event type, status, matched rule id, received
   time, category, channel.

**Verified.** `TraceSummaryTest` (3), `DisplayLabelsTest` (5, now including outcomes and
layers); all unit tests; `./scripts/test-all.sh`. On the emulator, with a seeded realistic Google
Maps match: collapsed and expanded trace, and technical details.

## Dashboard regrouped (#28, part B) (2026-09-30)

The dashboard was a flat column: a master switch, a full-width update button, three narrow buttons
of different widths, a refresh button, then two more switches at the bottom. It's now grouped:

- **Prompts on top, only when they apply:** update available; captures to share.
- **Status:** master switch, notification access, last navigation notification, and **last sent
  to watch** (readable, e.g. "Slight left · 70 m · Main St · ETA 17:47"). This comes from the new
  `NavigationController.status` (`WatchLinkStatus`), updated after every reduction.
- **Watch:** launch the watchapp when navigation starts. Dimmed and disabled when PebbleNTN is off.
- **Navigation:** navigation apps ("1 of 2 installed apps enabled"), rules ("105 official · 0 yours").
- **Troubleshooting:** debug history, help add app support (always reachable now, not only through
  the nudge), and **Reconnect notification access** (was "Refresh app").
- **Updates:** check now (with the version), and the weekly check.

The rows are full-width `ListItem`s with icons. Setting rows toggle when the whole row is tapped
(`Modifier.toggleable`, `Role.Switch`), which gives bigger touch targets and one TalkBack node.

**Verified.** `NavigationControllerTest.statusReportsTheLastInstructionSentAndClearsOnStop`; all
unit tests; `./scripts/test-all.sh`. Emulator screenshots top to bottom, with PebbleNTN off
(dependent rows dimmed), and at 150 % font scale.

**Noted, not changed.** "Last navigation notification" is in-memory, so it reads "No eligible
notifications yet" after an app restart even when debug history has events. It's pre-existing and
tracked in #28 follow-ups.

## UI basics: readable labels, back navigation, confirmations (#28, part A) (2026-09-30)

First slice of the UI review (#28), the groundwork the later slices build on:

- **`ui/format/DisplayLabels`:** the one place that turns identifiers into user-facing text:
  maneuvers (`SLIGHT_LEFT` → "Slight left"), dispositions (`CAPTURED_UNMATCHED` → "Not
  recognised"), event types, and package names → catalog app names (falling back to the package
  name). Used by debug history rows, the event detail and user rules. All strings are resources.
- **Back arrows** on Debug history and Rules (the other sub-screens already had them).
- **`ui/components/ConfirmDialog`** before every delete: all history, one event, one user rule.
  The destructive action is shown in the error colour.
- The Rules FAB shows an Add icon with a content description instead of the text "+". The detail
  field "Disposition" is now "Status".

**Verified.** `DisplayLabelsTest` (4: distinct readable label per maneuver, dispositions with a
fallback, event types, app names with a fallback); all 271 unit tests; `./scripts/test-all.sh`.
Emulator screenshots of Debug history, the event detail, both confirmations, Rules and Your rules.

## Share default documented; live navigation-app discovery (2026-09-30)

From the UI review (#28):

- **Share-to-help default.** The screen has preselected *Include street names* since `c151da6`
  (a deliberate choice: full text is what makes translations possible), but REQ-DEBUG-011 still
  said redacted was the default. Decision: keep full as the default and bring REQ-DEBUG-011 in
  line (full preselected with its privacy explanation; redacted one tap away).
  `ShareDiagnosticsViewModelTest` pins both.
- **Navigation apps installed while PebbleNTN runs.** Discovery ran only when the notification
  listener connected (process start), so a newly installed catalog app stayed unknown and its
  notifications were dropped by the allowlist until a restart. `NavigationAppInstallReceiver`
  (runtime-registered, unexported; `PACKAGE_ADDED` / `PACKAGE_REPLACED`, catalog packages only)
  and `MainActivity.onResume` now call `AppContainer.discoverInstalledApps()`. A debug-only
  manifest adds the fixture publisher to `<queries>`, so it's visible like every real catalog app.

**Verified.** `ShareDiagnosticsViewModelTest` (2) and `NavigationAppInstallReceiverTest` (5,
including a real broadcast); `./scripts/test-all.sh`. On the api34 emulator, from cleared app
data: the fixture app installed while *Manage navigation apps* was open appeared within seconds,
in the same process, and its next notification was captured.

## Google Maps lane guidance rules (2026-09-30)

**Trigger.** A shared full-diagnostics export (v0.0.29, en-US, Android 16, a drive in Belgium):
115 of 500 Google Maps updates unmatched, all lane guidance (`Use the left lane to merge onto …`,
`Use the right lane to take the … ramp to …`). The watch kept the previous step for the whole
approach. Every other match in the log was correct.

**Change (rules only, `google-maps-en-2026.09.3`).** `google-maps-use-lane-left-en` /
`-right-en` (priority 90) → SLIGHT_LEFT / SLIGHT_RIGHT, like keep left/right, plus classic-layout
`*-distance-title-en` variants (91). Below every turn rule, so an explicit turn in the same
sentence wins. Nine fixtures, including precedence, multi-lane, middle lane, the classic layout
and `Rerouting...`.

**Verified.** `workbench.py regression` (Google Maps 86/86), `GoogleMapsRulesRegressionTest`, and
`./scripts/test-all.sh`. Replaying the log, all 114 lane updates match and none of the 369
previous matches changes. `Rerouting...` and non-navigation notifications stay unmatched.

**Not in scope, noted.** On the en-US layout A (`70 m · Slight left onto …` in the title), the road
line repeats the distance, because the base rules take the whole title. Fixing that needs a
primaryText change across the base rules; it's a separate change.

## ETA carry-over across turn cards (#21; REQ-ANDROID-014) (2026-09-30)

**Problem.** Google Maps' classic turn cards (walking, and the en-CA/en-GB driving layout) carry no
ETA; only the overview cards between turns do. The watch's ETA line blanked out at every turn.

**Change (Android, `NavigationSessionReducer`).** `ReducerState.knownEta` remembers the session's
latest estimate (`secondaryText` / `etaEpochSeconds`, session id, when it was observed). An
instruction with neither field reuses it when it belongs to the same session and is at most
`ETA_CARRY_MAX_AGE_SECONDS` (300) old. Reuse doesn't refresh the age, a stop clears it, and it
never crosses sessions. Every bundled ruleset uses `secondaryText` for the arrival time (checked),
so carrying it is safe. `knownEta` is not persisted: after process recovery, the next overview
card supplies a fresh estimate.

**Verified.** `NavigationSessionReducerTest` 30/30 (6 new: carried within the session, own ETA
wins, epoch carried, never across sessions, dropped past the limit, reuse doesn't refresh age).
Simulating the carry-over on the shared walking log: all 112 matched instructions without
their own ETA get one. `./scripts/test-all.sh`.

**Next atomic task.** Merge; #23 waits on transit captures.

## Public-transit support (#20; REQ-WATCH-018, REQ-RULE-016) (2026-09-29)

**Protocol 1.1** (additive; major stays 1): maneuver code `TRANSIT = 12` and the optional key
`STOPS_REMAINING = 13` (`protocol/protocol-definition.json`, `examples/protocol-definition.json`,
`spec/200-architecture/Protocol.md`, the consolidated spec; generated `Protocol.kt` / `protocol.h`).
A pre-1.1 watchapp ignores the key and draws "?" for code 12. Verified on the emulator with the
v0.0.28 `.pbw`.

**Rules.** `stopsRemaining` rule output (schema + `RuleOutput`; the engine takes a number or the
first integer in text, never negative; the Python workbench mirrors it).
`google-maps-transit-ride-en` (priority 205): `Ride to <station>` → TRANSIT, station, ETA, stops.
Replaying the shared diagnostics log matches all 316 ride updates (stops 7 → 3).

**Android.** `Maneuver.TRANSIT`, `NavigationInstruction.stopsRemaining` (optional; stored state
without it still decodes, so no migration), the codec sends key 13, and the diagnostic export and
debug screens show it (string/plural resources).

**Watch.** A transit (train) glyph in the Classic/Bold/Outline packs at 48 px and emery 64 px
(`gen_maneuver_bitmaps.py`; the existing glyphs regenerate byte-identical). "N stops" / "1 stop"
takes the distance's place (`stops_text.c`, host-tested). The bitmap cache is sized from
`PBNTN_MANEUVER_TRANSIT`.

**Verified.** Android unit tests 254/254 (new: maneuver round-trip, instruction bounds, codec key
13 + minor 1, engine count parsing, state restore); workbench regression (Google Maps 77/77);
watch unit tests; `build-watchapp.sh` (all platforms); emulator screenshots of basalt + emery in
all three packs, `5 stops` / `1 stop`; old watchapp → "?". The linker's "LOAD segment with RWX
permissions" warnings come from the SDK 4.33.1 toolchain and appear on `main` too.

**Not covered (needs captures).** Boarding, transfer and alighting phrasings, bus/tram/ferry
variants, and non-English transit cards.

**Next atomic task.** Merge, then ride transit with the new build to confirm the stop countdown
and the Arriving hand-off on a real watch.

## Google Maps walking rules from a shared diagnostics log (2026-09-29)

**Trigger.** A shared full-diagnostics export (v0.0.25, en-US, Android 17) of a train ride followed
by a walk: 458 of 500 Google Maps notifications were unmatched. The watch showed nothing during
the ride and kept stale turn cards (`0 m`) between walking turns, and the road line on classic
turn cards repeated the distance.

**Change (rules only, `rules/bundled/google-maps/en.json`, `google-maps-en-2026.09.1`).**
- `google-maps-walk-arrive-in-en` (195): `Arrive in N min (D m)` → ARRIVE, with D as the distance.
- `google-maps-walk-overview-en` (195): `Walk N min (D m)` / `Arrive HH:MM · <dest>` → STRAIGHT,
  with the destination as the road line and the ETA, and no distance (D is the whole remaining walk).
- `*-distance-title-en` variants of the eleven turn/continue rules (base priority + 1): when the
  title is a bare distance, the road line comes from the text. The base rules are unchanged.
- Test contract: both engines now check `primaryText`, plus a new `noDistance` assertion
  (`GoogleMapsRulesRegressionTest`, `workbench.py check_fixture`). Nine new capture fixtures, with
  place names replaced.

**Split out.** Transit legs → #20 (feature request; a transit glyph needs a protocol maneuver
code). Carrying the ETA across turn cards → #21 (Android state across notifications, a later
release).

**Verified.** `workbench.py regression` (Google Maps 73/73); `GoogleMapsRulesRegressionTest`
(5/5); replaying the full log through the new rules leaves only the transit ride (316, #20) and
non-navigation notifications unmatched. `./scripts/test-all.sh` (see commit).

**Next atomic task.** Merge, then check with a real walking route that the ARRIVE/STRAIGHT
switching between overview cards doesn't vibrate annoyingly (Maps briefly flips between `Walk`
and `Arrive in` near the destination).

## Configurable watchapp auto-launch setting (REQ-WATCH-005, REQ-ANDROID-009, Issue #9) (2026-09-25)

**Requirement.** GitHub Issue #9 requested an option to disable automatic watchapp launch when navigation begins. Previously, auto-launch occurred unconditionally every time any navigation session started, which was disruptive for users driving with Android Auto, using rental car dashboard displays, or wanting to control when the Pebble watchapp appears. The consolidated spec and requirements stated auto-launch is user-configurable, but no UI or persistence repository existed to toggle it.

**Implementation.**
- **`WatchSettingsRepository`:** New repository (`data/WatchSettingsRepository.kt`) persisting `WatchSettings` (specifically `autoLaunchOnSessionStart`) to `SharedPreferences` (`"pebblentn_settings"`, matching `AppEnabledRepository`). Provides a thread-safe cached read `isAutoLaunchEnabled()` for callbacks and transports, and exposes `settings` and `autoLaunchEnabled` `StateFlow`s for the UI.
- **Single decision point & all launch call sites:**
  1. `NavigationSessionReducer` already gated `ReducerEffect.LaunchWatchApp` behind `state.settings.autoLaunchOnSessionStart` (since the reducer was introduced); what was missing was a persisted setting feeding it. That gate is the only session-start launch decision — `PebbleWatchTransport.launchApp()` does not re-check the setting (see the review follow-up below).
  2. `PebbleWatchTransport.send()` gates the `FailedDifferentAppOpen` fallback relaunch behind `autoLaunchEnabled()`, preventing unwanted relaunch mid-session when the user leaves the watchapp.
  3. `NavigationController` preserves `state.settings` on process restoration (`restore()`) and propagates settings updates via `onSettingsChanged()`.
- **UI:** Added "Launch watchapp when navigation starts" toggle to `DashboardScreen` and wired through `MainActivity` and `AppContainer`. Follows existing Material 3 / Compose UI architecture and Android string resource conventions (`R.string.dashboard_auto_launch`, `R.string.dashboard_auto_launch_hint`).
- **Data forwarding:** When auto-launch is disabled, notification parsing, rule evaluation, and data forwarding are unaffected: when the user opens the watchapp by hand, `WatchListenerService.onAppOpened` emits a synthetic `WATCH_READY` and the current navigation state is sent and then updated live. With the Core Devices companion that callback is the *only* readiness signal in this mode: the companion does not forward the watch's own `WATCH_READY`, and with no launch there is no autonomous READY either.

**Verification.**
- `WatchSettingsRepositoryTest`: Default enabled; immediate state flow emission on toggle; persistence across new repository instances.
- `NavigationSessionReducerTest`: Verified `autoLaunchDisabledDoesNotEmitLaunchEffectForGoogleMapsNotification`, `autoLaunchDisabledDoesNotEmitLaunchEffectForOsmAndNotification`, `autoLaunchDisabledThenManualWatchReadySendsCurrentStateAndContinuesForwarding`, and `toggleAutoLaunchMidNavigationDoesNotKillOrStop`.
- `NavigationControllerTest`: Verified `instructionWithAutoLaunchDisabledDoesNotLaunchOrScheduleAutonomousReady`, `autoLaunchDisabledThenManualWatchReadySendsState`, and `toggleAutoLaunchViaSettingsChangedUpdatesControllerState`.
- Documentation updated in `README.md` and `fastlane/metadata/android/en-US/full_description.txt`.

**Review follow-up (2026-09-28).**
- *Race removed:* `PebbleWatchTransport.launchApp()` no longer checks `autoLaunchEnabled()`. The reducer reads its settings copy (updated asynchronously via `AppContainer`'s `settings.collect`), the transport read the repository's cache directly; a toggle racing a session start could let the reducer record the launch and schedule autonomous READY while the transport skipped the launch — `watchReady` then went true for a closed watchapp and the session's one launch was spent. The `send()` relaunch keeps its check.
- *Manual-open path tested explicitly:* `WatchListenerService.appOpenedReadyMessage()` factors out the synthetic READY. `NavigationControllerTest.autoLaunchDisabledThenWatchappOpenedByHandSendsState` drives it with the setting off (no launch, nothing sent until the app opens, then exactly one `NAVIGATION_UPDATE`).
- *Two-emulator check:* `ManualOpenWithAutoLaunchOffTest` (androidTest; real persisted setting, controller and `WatchListenerService.onAppOpened`, recording transport per the spec's emulator limitation) logs the state message it sent; `scripts/test_manual_open_e2e.py` runs it on the Android emulator, then opens the watchapp on the Pebble emulator without any phone launch, injects that exact message and checks the screen switches from the waiting screen to navigation.
- *Commands:* `./android/gradlew -p android :app:testDebugUnitTest --tests '*NavigationControllerTest*'` (13/13); `./scripts/test-all.sh` (green, incl. lint); `./scripts/run-android-emulator.sh` + `scripts/test_manual_open_e2e.py --platform basalt` (PASS: waiting QR → "450 m → Rue de la Loi").
- *Blockers:* none. On-wrist confirmation with the Core Devices companion that `onAppOpened` fires for a launcher open (not only a phone launch) remains the hardware check.
- *Next atomic task:* merge; then on-wrist check of manual open with auto-launch off.

## MR review findings: description accuracy, listener-refresh reliability, per-app enablement UI (2026-09-18)

**Requirement.** Three findings from the fdroiddata MR review (!44999, manual on-device test by
MiggiV2) needed fixes, not just documentation changes.

**Finding 1 — description overstated non-Google-Maps support.** `full_description.txt` promised
maneuver arrow, distance, road and ETA on the watch for all four supported apps; a live Organic Maps
test showed maneuver as the `UNKNOWN` fallback glyph and empty ETA, because only the Google Maps
ruleset extracts those fields (Organic Maps/CoMaps/OsmAnd emit `maneuver = UNKNOWN` on purpose — see
the 2026-07-30 CoMaps entry above). **Fix:** the supported-apps list and Features bullet now state
per-app capability (Google Maps: full; the other three: distance + road, neutral marker, no ETA) and
note full parity is a future-update target. No functional change.

**Finding 2 — "Refresh app" didn't pick up a navigation app installed after the grant.** The
recovery path (REQ-ANDROID-012) already re-syncs installed catalog apps on `onListenerConnected`
(`AppContainer.onListenerConnected` → `EnabledAppRepository.syncInstalledApps`), so the plumbing to
*discover* a newly-installed app was correct — but on-device testing showed the button's
disable-then-enable toggle wasn't actually forcing a rebind: called back-to-back, the platform
coalesces the pair into a no-op, so only a real force-stop (which the button was meant to replace)
ever re-fired `onListenerConnected`. **Fix:**
`SystemNotificationListenerRefresher.refresh()` now separates the disable and the
enable-plus-`requestRebind` by 500 ms on the main looper instead of issuing them synchronously.
Regression test `refreshDisablesBeforeTheDelayedReenable` pins that the component is genuinely left
DISABLED in the gap (proving the re-enable is a distinct, later event); the two existing tests are
updated to run the main looper to idle before asserting the final ENABLED state.

**Finding 3 — onboarding disclosure promised per-app control that didn't exist.** The disclosure said
notifications are read from "navigation apps you enable," but no UI ever called
`EnabledAppRepository.setEnabled`, and `REQ-ANDROID-009` ("Settings SHALL include per-app
enablement") was unimplemented. Default-enable-on-discovery is correct per REQ-ANDROID-004 (opt-out
by design, not a bug) — the missing piece was the ability to opt back out. **Fix:** new
`ui/apps/NavigationAppsScreen.kt` (list of catalog apps with a `Switch` per app, capture-only badge,
wired through `MainActivity`'s `navigation-apps` route to
`EnabledAppRepository.observeEnablement()` / `setEnabled`), a "Manage navigation apps" entry point on
the dashboard, and reworded `onboarding_disclosure` / `onboarding_privacy_note` to describe the real
opt-out model and point at the new screen instead of a nonexistent "system settings" control.

**Verification.** `./scripts/validate-spec-assets.sh` OK (34 files); `./scripts/validate-rules.sh` OK
(19 apps, `<queries>` cross-check OK); `./android/gradlew -p android test lint assembleDebug` BUILD
SUCCESSFUL, 235 JVM unit tests / 0 failures, lint clean on all changed/new files. Compose screens in
this repo are not unit-tested directly (no existing precedent — verified via emulator per convention
elsewhere in this doc); on-device confirmation of `NavigationAppsScreen`'s toggle behavior and the
delayed-rebind fix's real-world effect (install an app after granting access, confirm it's picked up
without a force-stop) is still pending and should happen before this ships.

## OsmAnd navigation ruleset (2026-08-05)

**Requirement.** A user FULL diagnostics export (en-US, Android 16) showed 88 `net.osmand` events, all
unmatched — OsmAnd had no ruleset, so an actively-navigating OsmAnd user got nothing on the watch.
OsmAnd puts the whole step in the notification **title** as `"<distance> • <instruction>"`
(`BigTextStyle`; `text`/`subText` null), e.g. `"200 m • Turn right and go"`, `"700 ft • Turn right and
go"`; downloads/indexing (`"Downloading … map"`, `"Indexing map…"`) correctly stay non-maneuver.

**Shipped: `rules/bundled/osmand/en.json`** (packages `net.osmand` + `net.osmand.plus`, locale `en`),
modelled on `google-maps/en.json`: maneuver keyword against `combinedText` (== title here), distance
from the leading number+unit, road/instruction as primary text. **Turn-left/right are capture-confirmed;**
roundabout, U-turn, keep, slight, sharp, continue and arrive are authored from OsmAnd's known English
phrasing and marked pending capture (the app stays `captureOnly` in the catalog, like CoMaps/OM, so it
keeps inviting captures). **ARRIVE sits at priority 40** — below every maneuver — applying the same
lesson as the localized Google Maps fix: the title carries the destination road name, so an explicit
maneuver must win; `arriveRanksBelowEveryManeuverRule` and an `*-arrive-stem-in-road-name` fixture pin
it. `continue` matches only `Go straight`/`Continue`, never the bare `"and go"` that ends every turn
title. Fixtures `rules/fixtures/osmand.json` (15: 6 capture, 9 synthetic); `OsmandRulesRegressionTest`
(JVM) + workbench regression (now google-maps + comaps + organic-maps + osmand).

**Verification.** `./scripts/validate-rules.sh` OK; workbench 64/64 + 7/7 + 5/5 + 15/15; JVM
`:app:testDebugUnitTest` + `lint` BUILD SUCCESSFUL.

**Deferred (same log).** Google Maps approaching-a-POI state (`"60 m · vehicle inspection Deurne"`,
ProgressStyle, distance + destination name, no maneuver word) is still unmatched — same arrival-approach
gap as the bare-address case; matching "distance · anything" is unsafe without a dedicated signal.

## Non-breaking-space fix + Google Maps "classic" layout; OM fixture re-pinned (2026-08-05)

**Requirement.** Four more user diagnostics exports analysed. They surfaced one **critical** defect and
one coverage gap, plus a real Organic Maps capture.

**Critical: distances use U+00A0 and were silently dropped off-device.** Every navigation app formats
the distance with a non-breaking space between number and unit (`"92 m"`, `"350 m"`,
`"0 yd"`, `"90 m"` — confirmed by hex-dumping the real captures). Java's `\s` on the desktop
JVM does **not** match U+00A0, so `DistanceParser` and the CoMaps/Organic-Maps title regexes failed on
the true input; the shipped CoMaps/OM rules matched **nothing** on the real byte, and Google Maps turns
lost their distance. It only "worked" in a 0.0.15 field log because Android ART's `\s` happens to be
Unicode-aware — behaviour our JVM unit tests never exercised (fixtures used ASCII spaces). **Fix:**
`SnapshotFields.resolve` now maps every Unicode space separator (`Character.SPACE_SEPARATOR`, i.e.
U+00A0/U+202F/U+2009/…) to an ASCII space before any condition or extractor runs — deterministic and
identical on JVM and ART; the stored snapshot is untouched so diagnostics keep the raw text. Locked by
`SnapshotFieldsTest` and by re-pinning the CoMaps/OM/Google fixtures to carry a real ` `.

**Gap: Google Maps "classic" (non-ProgressStyle) layout was unmatched.** Two layouts are live in the
field: ProgressStyle (en-US) puts the whole step in the title (`"350 m · Turn left onto X"`, matches);
the classic layout (en-CA/en-GB, `template=null`) splits it — title = distance, text = instruction. Its
**turns** already match via `combinedText`, but the cruising state is a bare `"toward <road>"` in `text`
with no leading verb, which `google-maps-continue-en` (requires head/continue/go/proceed) missed, so
those drivers got nothing. **Shipped:** `google-maps-toward-en` (priority 40) matches `^\s*towards?\s`
in `text` → `STRAIGHT`, distance read from **title only** (avoids grabbing the trip total `"166 km"`
from subText when the title is absent), road as primary text. English only for now — other locales need
their own captures. Turn variants of this layout still want one FULL mid-turn capture to confirm wording.

**OM fixture re-pinned.** A real en-GB Organic Maps capture (`app.organicmaps`, `"90 m"` + street)
appeared, matching the from-source design exactly; `capture-90m` is now `source=capture` (street was
redacted in the privacy-safe export, so a representative name stands in; the distance + U+00A0 are real).

**Verification.** `./scripts/validate-rules.sh` OK; workbench regression 58/58 + 7/7 + 5/5; JVM
`:app:testDebugUnitTest` + `lint` BUILD SUCCESSFUL (adds `SnapshotFieldsTest`, 4 Google Maps fixtures).

**Deferred (from the same analysis, not yet built).** Duplicate flooding — OM re-posts the identical
`"90 m"` ~16×/step and Google Maps updates frequently; a "suppress if identical to last-sent" coalesce
would cut watch/BLE traffic. Google Maps arrival: as you approach, the title becomes the bare
destination address (`"Torstraße 49"`) → currently `CAPTURED_UNMATCHED`; an ARRIVE opportunity.

## CoMaps support: distance + street ruleset; arrow spike (2026-07-30)

**Requirement being implemented.** A maintainer report ("tried CoMaps but it doesn't detect the
movement") with a real capture: 65 identical events, `app.comaps.google`, all `CAPTURED_NON_MANEUVER`,
`title="92 m"`, `text="Kroonstraat"`, everything else null. Two causes: (1) no CoMaps ruleset existed
(only `google-maps/`), so nothing matched → no watch output; (2) CoMaps (an Organic Maps fork) never
puts the turn direction in text — it's a graphical arrow only.

**Shipped: `rules/bundled/comaps/any.json`** (locale-agnostic, one rule `comaps-navigation-step`,
packages `app.comaps.google` + `app.comaps.fdroid`). Gated on a leading distance in the `title`
(number + unit), it extracts `distanceMeters` from the title and the road from `text`, and emits
`maneuver = UNKNOWN` **on purpose** — the watch shows distance + road with its neutral UNKNOWN glyph
rather than a fabricated arrow (matched instructions forward regardless of maneuver;
`debug_maneuver_unknown_hint` already exists). Auto-loaded by `AssetRuleRepository` (recursive asset
walk). Fixtures `rules/fixtures/comaps.json` (7, incl. the real capture + non-navigation negatives);
regression `ComapsRulesRegressionTest` (JVM, authoritative) and the workbench subset engine (now runs
google-maps **and** comaps). Side effect resolved: these captures now match (disposition MATCHED), so
they no longer sit as `CAPTURED_NON_MANEUVER` — no `ManeuverHeuristic` change needed.

**Arrow spike — verdict: icon-name mapping infeasible.** Read Organic Maps `NavigationService.java`
(CoMaps' upstream): title = `distToTurn`, text = `nextStreet`, `setSmallIcon(ic_splash)` (static),
and the turn arrow is `carDirection.getTurnRes(exitNum)` rendered to a **Bitmap** via
`Graphics.drawableToBitmap` and set with `setLargeIcon(Bitmap)`. A NotificationListener therefore reads
the large icon back as `Icon` `TYPE_BITMAP` — pixels only, **no resource id/name to map**; the only
resource-backed icon is the turn-agnostic splash. Real arrows would require **image template-matching**
the large-icon bitmap against OM/CoMaps' turn-glyph set — feasible but a separate milestone (tint
varies; roundabouts composite the exit number into the bitmap). Not built now; distance+street with the
neutral marker is the honest shippable state. Same structure almost certainly covers Organic Maps
(`app.organicmaps`) — deferred until a real OM capture confirms it.

**Verification.** `./scripts/validate-rules.sh` OK (schema); workbench regression 54/54 + 7/7; JVM
`ComapsRulesRegressionTest` + `GoogleMapsRulesRegressionTest` BUILD SUCCESSFUL. Not yet exercised
end-to-end on the emulator (rule pipeline is the same proven path as Google Maps).

**Organic Maps added (2026-07-30).** `rules/bundled/organic-maps/any.json` (rule
`organic-maps-navigation-step`, package `app.organicmaps`) mirrors the CoMaps rule — justified by
reading OM's `NavigationService.java` directly (CoMaps is a fork of it; identical notification
construction). Fixtures `rules/fixtures/organic-maps.json` are synthetic (no real OM capture yet, to be
re-pinned as `source=capture` later); `OrganicMapsRulesRegressionTest` (JVM) + workbench regression
(now google-maps + comaps + organic-maps). Schema OK; 54/54 + 7/7 + 5/5; JVM green.

**Next atomic task.** Await maintainer's call on whether to scope arrow template-matching as a
milestone; re-pin the OM fixtures against a real Organic Maps capture when available.

## Localized ARRIVE demoted below the maneuver rules (2026-07-29)

**Bug (v0.0.15, introduced by f2b3e90).** The generated `google-maps-arrive-<lang>` rules match a
bare *prefix stem* — `arriv`, `ziel`, `llega`, `giunt`, `bestemming` — against `title` at priority
200, the top of the ladder. `title` also carries the destination road name, so any road beginning
with the stem was classified ARRIVE and short-circuited every turn rule below it: `Links abbiegen
auf Zielstattstraße` (Munich) → ARRIVE instead of LEFT, `Tournez à gauche sur Rue de l'Arrivée`
(Paris 15e) → ARRIVE instead of LEFT. On the watch: the arrival glyph mid-route, and no further
turns for that step. `en.json` is unaffected — it is hand-authored and matches whole words.

**Why not a tighter stem.** Constraining the German stem with an inflection suffix list fixes
German, but not French: `Arrivée` is a well-formed inflection of `arriv`, so no lexical pattern
separates it from a genuine arrival. The problem is structural — a maneuver-word match against a
field containing proper nouns is unsafe at the top of the ladder, in any language.

**Fix.** `gen_localized_google_maps.py` emits ARRIVE at priority **40**, below every maneuver rule
(continue is 50, turns 100), and the rule is listed last so the file reads in evaluation order. No
regex change, no per-language keyword list. A title carrying an explicit maneuver now resolves as
that maneuver; only a title with no maneuver word falls through to ARRIVE — which is what real
arrival phrasings look like (`Ziel erreicht`, `Sei arrivato a destinazione`, `Has llegado a tu
destino` all still ARRIVE). The "title only, never `combinedText`" guard is unchanged; it addresses
a different failure (the localized arrival word in the `subText` ETA) and is still needed.
Rulesets regenerated as `google-maps-<lang>-2026.07.5`.

**Tests.** Six fixtures (`*-arrive-stem-in-road-name`, one per localized ruleset plus the
no-maneuver German variant asserting `Richtung Zielstattstraße` → STRAIGHT) pin the classification,
and `localizedArriveRanksBelowEveryManeuverRule` pins the ladder itself so a future regeneration
cannot quietly restore priority 200.

Commands: `python3 tools/rule-workbench/gen_localized_google_maps.py`, `./scripts/validate-rules.sh`,
`./android/gradlew -p android test`.

**Related gaps filed alongside this and NOT addressed here:** missing `de` coverage for
`Fußgängerübergang nehmen` and `Nach Osten/Süden/…` compass headings, and the locale gate reading
`Locale.getDefault()` rather than the notification's language. (A third gap noted here originally —
`DistanceParser` never parsing Google Maps' U+00A0-separated distances — has since been fixed; see the
2026-08-05 entry.)

## Nudge-noise filter + ProgressStyle progress capture (2026-07-29)

Prompted by a maintainer's own log: 64 of 65 captured Google Maps notifications were non-maneuver
updates (road names/numbers like "A184", driving-mode cards) that correctly don't match but flooded
the "share to help" count; the one real turn-by-turn notification (ProgressStyle + ETA) matched fine.

**Nudge-noise filter.** `ManeuverHeuristic.looksLikeManeuver(text)` — true if the text has an ETA
clock (`HH:MM`, present on real turn-by-turn notifications, absent on road-name updates; language- and
app-independent) or a maneuver keyword in a supported language. `DebugHistoryRepository` now records
an unmatched capture as `CAPTURED_UNMATCHED` (a real gap → counted for the prompt) only when it looks
like a maneuver, else `CAPTURED_NON_MANEUVER` (kept for debugging, not counted). Net effect: the
maintainer's log now nudges 0 (nothing to fix), while a genuine unsupported-language capture (Fabio's
Italian, ETA present) still surfaces. Unit-tested (`ManeuverHeuristicTest`, repository test).

**ProgressStyle progress capture (investigative).** The Android 16 `ProgressStyle` navigation
notification carries the next-maneuver distance in a custom view we deliberately don't read
(REQ-SEC-003), so it isn't in any readable text field — confirmed from the log (title + ETA only, no
distance). Its structured progress (`getProgress`/`getProgressMax`) is a whole-trip tracker, not the
distance-to-turn. To turn that from guess to data, the snapshot now captures the documented numeric
`EXTRA_PROGRESS`/`EXTRA_PROGRESS_MAX` when present — non-content, non-personal integers, kept OUT of
`combinedText` (no false distance) and not yet used for extraction. REQ-SEC-003 updated to permit
these documented numbers. A full log during navigation will now reveal whether the progress counts
down per maneuver (usable) or up over the trip (a dead end for maneuver distance). No fabricated
extractor was shipped.

## Share-to-help: choose redacted vs full (2026-07-28)

The dashboard nudge no longer claims "with no personal data" (the flow now offers a full option too).
On "Review & share", `ShareDiagnosticsScreen` presents a choice (REQ-DEBUG-011): **Redacted** (default,
privacy-safe) or **Include street names** (full/raw), the latter carrying the privacy explanation and
a note that it is more valuable — it lets maintainers add missing direction/turn-word translations
for the user's language. `ShareDiagnosticsViewModel` gains a selectable mode and rebuilds the capped
preview per mode; `shareViaEmail` takes the mode so the attachment is named safe/full accordingly.
The screen scrolls (fixed-height preview) so the added selector doesn't squeeze it. Verified on the
api34 emulator: nudge text updated, the selector switches the payload (preview shows PRIVACY_SAFE vs
FULL), and a full-mode share writes `pebblentn-diagnostics-full.json`.

## Localized Google Maps rules + multilingual redaction (2026-07-28)

**Trigger:** a shared privacy-safe log from an Italian user (Fabio Pelagatti) whose Google Maps
notifications matched nothing. Diagnosis: the bundled rules were English-only, and the redactor's
keep-list was English-only too, so the maneuver words were stripped and the log couldn't even be
used to author the fix.

**Localized rulesets.** Added `bundled/google-maps/{it,fr,es,de,nl}.json`, generated by
`tools/rule-workbench/gen_localized_google_maps.py` from a compact per-language keyword table. They
mirror en.json's priority ladder (arrive > roundabout > u-turn > sharp > slight > keep > turn >
continue) and extractors; only the condition regexes differ. Turn L/R is the catch-all and matches
the localized "to the side" phrase; sharp/slight/keep are refinements above it (modifier + direction,
order-independent) that degrade to a plain turn if they miss. ARRIVE matches the title only (the ETA
in subText carries a localized "arrive" word). The app already loads every locale `.json` and the
engine filters by device language, so no app change was needed. **Fixtures are synthetic** (authored
from documented Google Maps phrasings) — the wording, especially sharp/slight/keep, needs validation
against real captures per language. 37 localized fixtures added; both regression harnesses
(`workbench.py`, `GoogleMapsRulesRegressionTest`) now load all locale files — 54/54 green.

**Multilingual redaction.** `Redactor.KEEP` gains maneuver/direction words for it/fr/es/de/nl
(destra, tournez, abbiegen, rotonde, …). These carry no personal information; road/place names are
exactly the words NOT on the list, so they still redact. Now a privacy-safe log from a non-English
user preserves the maneuver structure and can drive that language's rules. `RedactorTest` proves the
Italian/German maneuver survives while the road name is redacted.

**Export locale.** The privacy-safe export metadata now includes the device `locale` (e.g. "it-IT"),
which the spec (spec/300-data/ExportFormat.md) already called for but the implementation omitted — it
tells a maintainer which language a shared log can improve, without any personal data.

## In-app update check + <queries> fix (2026-07-26)

**Milestone:** Android enhancement (new REQ-ANDROID-013) plus a correctness fix to the catalog work.

**Update check (REQ-ANDROID-013).** The app now detects a newer version of itself:
- `AppVersions` — pure dotted-version comparison (tolerant of a leading `v`, differing lengths,
  pre-release suffixes; junk never reads as newer).
- `ReleaseFetcher` / `GitHubReleaseFetcher` — reads `tag_name` from
  `api.github.com/repos/optio/PebbleNTN/releases/latest` via `HttpURLConnection` (no new dependency).
  This is the app's **first and only network call**: an unauthenticated GET that sends no user or
  notification data. Best-effort — any failure returns null.
- `UpdateCheckRepository` — checks at most once a week (self-throttling via a persisted last-check
  time) and on demand; persists the last-known latest version so the prompt survives restarts;
  exposes `StateFlow<UpdateState>` and an `autoCheckEnabled` `StateFlow`.
- **Opt-in automatic check.** `INTERNET` is a normal install-time permission — Android grants it
  silently and there is no runtime prompt to defer, so a setting (not a permission request) gates
  automatic network use. The weekly auto-check is **off by default**; `AppContainer.start()` fires it
  only when the toggle is on, so with it off the app makes no network connection on its own. The
  manual "Check for updates" button always works (an explicit tap = consent for that one check), and
  turning the toggle on runs an immediate check.
- Wiring: the dashboard shows a "Check for updates" button near the top (visible on launch — the main
  way to check since auto-check is off by default), the update card when one is available (versions, a
  Download-latest button to the releases page, uninstall/reinstall guidance), and a "Check weekly"
  toggle in the footer. The manual check reports its outcome via a Toast.
- Added `android.permission.INTERNET`, and a transparency line to the onboarding disclosure. No upload
  occurs, so REQ-SEC-002 still holds.
- The dashboard `Column` is now scrollable — with the accumulating cards it otherwise clipped the
  footer controls off-screen.

**`<queries>` fix.** The previous catalog expansion added 13 apps to the catalog but not to the
manifest `<queries>`. On Android 11+, `InstalledAppsProvider` uses `getPackageInfo`, which is subject
to package visibility, so those apps were invisible → never discovered as installed → never enabled →
their notifications dropped. (The share-to-help emulator test only worked because the debug fixture
publisher shares our signing key, which grants visibility.) All catalog packages are now declared in
`<queries>`, and `validate_catalog.py` gained a cross-check that fails if the manifest and catalog
drift apart (verified: 20 packages covered).

**Verification.** `test lint assembleDebug` and full `test-all.sh` green. New unit tests:
`AppVersionsTest` (comparison edge cases) and `UpdateCheckRepositoryTest` (weekly throttle, force,
update detection, failure retention, persistence, auto-check default off). Emulator (api34, real
network): with auto-check off (default) a fresh launch made **no** GitHub call and showed no card;
turning on the "Check weekly" toggle triggered an immediate check that saw v0.0.13 vs the installed
0.0.12 and showed the update card; the download button opened the releases page; the manual "Check
for updates" reported "An update is available" via Toast. The dashboard scrolls so all controls stay
reachable.

## Share unmatched captures to help add support (2026-07-26)

**Milestone:** Android enhancement (new REQ-DEBUG-011). Watch and protocol unchanged. Builds on the
existing redacted export (`ExportBuilder` PRIVACY_SAFE, `Redactor`, `DiagnosticShareManager`).

**Problem.** Adding support for a new app needs real captured notifications, but nothing invited the
user to contribute the captures the app already had for apps without rules.

**Design.**
- **Detection.** `DebugEventDao.observeCountByDisposition` + `DebugHistoryRepository.observeUnmatchedCount()`
  give a live count of `CAPTURED_UNMATCHED` events (captures no rule matched).
- **Nudge.** The dashboard shows a prompt card when that count > 0, stating no personal data is
  shared, leading to a review screen.
- **Review.** `ShareDiagnosticsScreen` explains what's shared and shows the exact PRIVACY_SAFE
  (redacted) payload — road names/destinations → ▮, only maneuver keywords/digits/units and the
  package name remain — so the user can verify before sending. Preview is capped for display; the
  attachment carries all included events.
- **Email + 10 MB cap.** `DiagnosticExporter.buildCapped(mode, maxBytes)` keeps only the newest
  events that fit (events are newest-first; binary search over the count), reporting how many
  survived. `DiagnosticShareManager.shareViaEmail` writes the redacted file, then opens an email app
  via `ACTION_SEND` + a `mailto:` selector with the recipient (`share_logs_recipient` — a resource
  the maintainer fills in later), subject and body prefilled and the JSON attached; falls back to the
  generic chooser if no email app is present. Nothing is sent automatically.

**Verification.** `test lint assembleDebug` and full `test-all.sh` green. New unit tests:
`buildCappedKeepsNewestEventsUnderTheByteCap` (fits the cap, drops oldest, keeps newest, still
redacted) and `unmatchedCountCountsOnlyCapturesWithNoMatchingRule` (excludes matched events).
Emulator (api34): posted an unmatched capture via the fixture publisher → the dashboard nudge
appeared with the count → the review screen showed the redacted dataset (2 KB, 3 events) → "Share via
email" wrote `pebblentn-diagnostics-safe.json` and opened the email flow with it attached. Note: on
the AOSP emulator the `mailto:` selector surfaced the system share sheet (Gmail present) rather than
jumping straight into the mail app; on a device with a default mail app it targets email directly —
consistent with the "where the platform allows" wording. The recipient address is an empty
placeholder until provided.

## Expanded navigation-app catalog (2026-07-26)

**Milestone:** data change to `rules/catalog/navigation-apps.json` (REQ-ANDROID-004/005). No code
change; the catalog is the single source of truth, staged into app assets by Gradle.

Added 13 common navigation apps so the companion app detects them and captures their notifications
(enabled by default on first discovery, per REQ-ANDROID-004). All are **capture-only**
(`hasOfficialRules: false`): they are detected and their notifications captured for rule authoring,
but turn-by-turn watch output still requires official parsing rules authored from real captured
fixtures (REQ-ANDROID-005; AGENTS rule 14 forbids rules without fixtures). Google Maps remains the
only app with official rules.

Identifiers added (verified against the Play Store / F-Droid): CoMaps (`app.comaps.google`,
`app.comaps.fdroid`), Maps.me (`com.mapswithme.maps.pro`), Mapy.com (`cz.seznam.mapy`), Amap/Gaode
(`com.autonavi.minimap`), Sygic (`com.sygic.aura`), Yandex Navigator (`ru.yandex.yandexnavi`), Yandex
Maps (`ru.yandex.yandexmaps`), Petal Maps (`com.huawei.maps.app`), Magic Earth
(`com.generalmagic.magicearth`), TomTom GO Navigation (`com.tomtom.gplay.navapp`), TomTom AmiGO
(`com.tomtom.speedcams.android.map`), 2GIS (`ru.dublgis.dgismobile`), Baidu Maps
(`com.baidu.BaiduMap`). Waze, OsmAnd, Organic Maps and HERE WeGo were already present.

**Verification.** `validate-rules.sh` passes (19 apps); `NavigationAppCatalogTest` gains a case that
locks every new package→appId mapping and asserts capture-only; `test lint assembleDebug` green; the
merged debug-APK asset contains all 19 apps. Captured notifications from these apps appear in Debug
History, which is where a maintainer collects the fixtures needed to author each app's rules.



## "Refresh app" — notification-listener recovery (2026-07-25)

**Milestone:** Android-side enhancement (new REQ-ANDROID-012). Watch and protocol unchanged.

**Problem.** Android sometimes leaves a `NotificationListenerService` nominally connected but stops
delivering `onNotificationPosted`, so navigation running on the phone never reaches the watch. The
user's remedy was to force-stop and relaunch the app, which makes the platform rebind the listener.

**Design.** A "Refresh app" action on the dashboard does that rebind on demand, no restart. The logic
sits behind a `NotificationListenerRefresher` `fun interface` (mirroring `NotificationAccess`), with
`SystemNotificationListenerRefresher` doing two things, weakest-to-strongest: `requestRebind`
(the supported API-24+ call) and toggling the listener component off/on via `PackageManager` with
`DONT_KILL_APP` — the programmatic equivalent of the force-stop, which forces a fresh bind even when
the binding is wedged, while keeping our process and the visible UI alive. The access grant lives in a
separate secure setting keyed by component name, so it survives the toggle. On success the platform
re-fires `onListenerConnected`, re-delivering the current notifications.

- `di/AppContainer.kt` exposes `notificationListenerRefresher`; `ui/MainActivity.kt` wires the
  dashboard `onRefreshApp` to it.
- `ui/dashboard/DashboardScreen.kt` adds the button, an explanation ("If navigation is running on
  your phone but your watch isn't picking it up…"), and a Snackbar confirmation. Strings are Android
  resources.

**Verification.** `./android/gradlew -p android test lint assembleDebug` green. New Robolectric test
`NotificationListenerRefresherTest` proves the refresh leaves the listener component enabled,
including recovery from a previously-disabled component. On-device visual confirmation of the button
is pending an Android emulator run (the change is a standard Compose addition with a working preview).

## Fuller, larger idle message (2026-07-25)

The idle state now reads "No navigation detected. If navigating, open PebbleNTN on your phone."
instead of "No navigation" — it also nudges the user to foreground the companion app, since a watch
that hears nothing looks the same whether nothing is navigating or the app just isn't running. Shown
at the same large font family as "Connecting". Three fixes made this land correctly:

- `s_message_buf` was **32 bytes**; longer strings (and, it turns out, the earlier "Open the Pebble
  app on your phone" attempt) overflowed it, so `snprintf` truncated mid-word. That truncation — not
  any text-layout clipping — was the "…your pho" artifact seen while building the connection hint.
  The buffer is now **96 bytes**. (The disconnected hint stays "Open the Pebble app" by choice; it
  reads better short.)
- With the buffer fixed, the plain-message renderer's font candidates start at 28 again (matching
  "Connecting"). `fit_font` picks the largest whose widest word still fits the width, so a short line
  stays 28 while this longer one steps down and wraps.
- The fit box reserves a ~20px vertical margin, so `fit_font` steps down before the text reaches the
  top/bottom edges: without it a long message packs edge-to-edge and reads as cramped. The idle line
  now renders at 18px on basalt with breathing room, larger on emery/chalk — verified on all three
  emulators with no truncation.

## Companion-app connection hint (2026-07-25)

**Milestone:** post-M12 watch-side enhancement (new REQ-WATCH-017). Protocol and Android unchanged.

**Problem.** When the watchapp launches and nothing answers, it sat on "Connecting" forever, with no
clue that the reason is usually a missing Android companion app.

**Feasibility finding.** A watchapp cannot detect whether a specific Android companion app is
installed. The SDK's `connection_service_peek_pebble_app_connection()` reports only whether the
*Pebble mobile app* is connected, and `connection_service_peek_pebblekit_connection()` on Android
just mirrors that (PebbleKit messages route through the Pebble app), so neither can single out the
PebbleNTN app. The only reliable "companion app is alive" signal is receiving an AppMessage in reply
to WATCH_READY — and the Android side always answers it, sending NO_ACTIVE_NAVIGATION when idle
(`NavigationSessionReducer.onWatchReady` → `sendCurrent`), even synthesizing readiness on connect if
the Pebble app swallows the handshake (`NavigationController.scheduleAutonomousReady`). So detection
is impossible; a handshake timeout is the correct trigger.

**Design (`main.c`).** A 5-second watchdog runs from launch. "Connecting" now shows a seconds
countdown (`MSG_CONNECTING`). The first inbox message sets `s_heard_from_phone` and retires the
watchdog for good, so a real state can never be overwritten. On timeout the hint branches on
`connection_service_peek_pebble_app_connection()`: connected → an install QR (`MSG_QR`); not
connected → "Open the Pebble app". Subscribing to the connection service restarts the watchdog when
the Pebble app reconnects, so a watch that was out of range gets a fresh chance. The QR is drawn on a
forced-white field (its quiet zone must be white regardless of an inverted theme) and, on a round
display, centred without a caption so nothing lands under the bezel.

**QR asset.** The encoded URL (the GitHub releases page) is fixed, so the QR is a committed static
resource, not built in CI. `tools/gen_connect_qr.py` generates it once with `pyqrcode` (a pure-Python
encoder, located via the uv cache when not installed) at version 3 / EC-L (29×29) — the smallest that
holds the 43-byte URL, keeping the modules large. It bakes no quiet zone (the watch draws the white
field), rendered at 4 px/module → 116×116, matching gen_maneuver_bitmaps' grayscale PNG writer.
Declared as `CONNECT_QR` (`1BitPalette`) in `package.json`.

**Message rendering.** The plain-message renderer fits its font (28 → 24 → 18 → 14) and centres
vertically, so a short line stays as large as "Connecting" while a long one steps down and wraps.

**Verification.** Full `./scripts/build-watchapp.sh` links all five platforms warning-free. On the
basalt/chalk/emery emulators: the countdown shows and decrements; a nav update during the countdown
cancels the watchdog and no hint follows; with the Pebble app connected but no reply the install QR
appears after 5 s (caption on rect, centred bare on round chalk); a message after the hint replaces
it; and the "Open the Pebble app" text renders un-clipped (checked with a throwaway build that forced
the branch, since disconnecting emulator BT also severs the tool's control channel). The QR's actual
scannability is an on-device check — the committed PNG is a real, library-generated code.

## On-watch backlight and vibration settings (2026-07-21)

**Milestone:** post-M12 watch appearance/behaviour enhancement (new REQ-WATCH-015, REQ-WATCH-016).
Android build unaffected — watch-side only, protocol unchanged.

**Requirements implemented.**

- **REQ-WATCH-015 — Backlight setting.** New on-watch setting keeps the backlight lit while the
  watchapp is the foreground app. Defaults to **Watch default** (no additional backlight; the watch's
  own automatic behaviour is untouched) and adds three levels. The Pebble SDK gives apps no backlight
  *brightness* control (only on/off via `light_enable`), so the three "intensity" levels are the
  honest proxy the hardware allows — how long the light is held after activity: **Low** = ~3 s boost
  around each update, **Medium** = ~10 s, **High** = steady-on for the whole session. Implemented with
  `light_enable(true)` plus an `AppTimer` for the timed levels; the app only ever calls
  `light_enable(false)` to release control when it was the one holding it (`s_backlight_forced`), so
  switching back to Watch default (or exiting) hands automatic control back to the watch cleanly.
- **REQ-WATCH-016 — Vibration setting.** Two new rows: a **pattern** (Off default / Single / Double /
  Triple / Long) and a **strength** (Light / Medium default / Strong). The SDK gives apps no vibration
  *amplitude* control, so strength is realised as pulse length via `vibes_enqueue_custom_pattern` — a
  longer buzz reads as stronger, and each level is genuinely distinct (100 / 220 / 400 ms). It fires
  only on genuinely new information (a changed maneuver **or** changed primary text), never on a plain
  resend as the distance ticks down, honouring REQ-WATCH-009. A non-Off pattern supersedes the phone's
  simple maneuver-change pulse; Off preserves the original behaviour. Changing either row previews the
  buzz so it can be felt in the menu.

**Design.** Both are watch-side settings in the existing `theme.{h,c}` store, mirroring the accent /
glyph / ETA settings exactly: new enums, `settings_*` getters/setters, `*_name` label functions, and
persisted values under new keys (`PERSIST_KEY_BACKLIGHT` 7, `PERSIST_KEY_VIBE_PATTERN` 8,
`PERSIST_KEY_VIBE_INTENSITY` 9). `settings_vibe_play()` and `settings_backlight_hold_ms()` live in
`theme.c` so the navigation path (`main.c`) and the settings preview (`settings_window.c`) share one
implementation. `settings_window.c` gains three toggle-in-place rows; `main.c` gains the backlight
`AppTimer` machinery and the new-info vibration gate. No protocol or Android change — consistent with
the other render/behaviour settings.

**Commands executed.**

```bash
./scripts/test-watchapp-unit.sh          # host C units — PASS (unchanged units still green)
gcc -std=c11 -fsyntax-only -Werror theme.c  # syntax-checked new logic against a minimal stub — clean
./scripts/validate-spec-assets.sh        # PASS (manifest hashes resynced)
./scripts/version.sh --check             # Version OK: 0.0.10
```

**Manifest.** REQ-WATCH.md and WatchUI.md are integrity-protected; their hashes were resynced after
the additions. Also resynced **README.md**, whose stored hash was already stale on the base branch —
automated `[skip ci] Readme update` commits (badge/download counters) had drifted its content after
the last manifest-touching commit without resyncing, so `validate-spec-assets.sh` was already red
before this change. README content was not modified here; only its recorded hash was corrected.

**Verification.** The originating session had no Pebble SDK, so the `.pbw` build and emulator
acceptance were deferred; both have since been run on an SDK host before merge:

```bash
./scripts/build-watchapp.sh   # all five platforms link clean, no warnings
./scripts/test-all.sh         # spec assets, protocol, version, C units, rules, Android test+lint
```

On the basalt emulator: the three new rows render with the right defaults (Watch default / Off /
Medium) in the right order, every row cycles through its full value list and wraps, all nine
top-level rows stay reachable, the values survive an app relaunch (including an upgrade over an
install that predates keys 7–10), and navigation rendering is unaffected. Note that the emulator's
framebuffer cannot show the backlight or the vibration motor, so the *actuation* of REQ-WATCH-015/016
— light actually lit, motor actually buzzing — remains a hardware-only check; what the emulator
verifies is the settings state machine driving them.

`capture_screenshots.py` row indices were updated to stay in sync with the new menu.

## Backlight colour on RGB hardware (2026-07-21)

**Milestone:** extends REQ-WATCH-015 in the same change set, before merge.

**Requirement.** Pebble Time 2 has a colour backlight LED, exposed by the SDK as `light_set_color()`,
`light_set_color_rgb888()` and `light_set_system_color()` and identified at compile time by
`PBL_RGB_BACKLIGHT` (per `pebble_sdk_platform.py`, defined for **emery** only). REQ-WATCH-015 now also
covers a backlight **colour** on that hardware, defaulting to the user's own.

**Design.**

- `theme.{h,c}` gain `BacklightColorId` (Watch default + 10 tints), persisted under
  `PERSIST_KEY_BACKLIGHT_COLOR` 10, and `settings_apply_backlight_color()`. Tints are pushed with
  `light_set_color_rgb888()` rather than `light_set_color()`: `GColor` carries only 2 bits per
  channel, too coarse for "warm white" to read as anything but yellow.
- `main.c` applies the tint immediately before `light_enable(true)`, so the LED comes up in the
  chosen colour instead of flashing the previous one. No teardown — the system resets the tint on app
  exit or notification preempt.
- `settings_window.c` branches on `PBL_RGB_BACKLIGHT`. With RGB the Backlight row opens a door
  holding **Duration** (cycles in place) and **Colour** (opens a tint list), reusing the accent
  colour door's structure. Without RGB, neither door is compiled and the row cycles duration in place
  exactly as before, so nothing is offered that the hardware cannot do.
- The tint helpers are themselves inside `#ifdef PBL_RGB_BACKLIGHT`. The SDK's no-op stubs are
  argument-discarding macros, so calling them unguarded left the colour table unreferenced and the
  call site evaluating to a bare `0` — two warnings per non-RGB platform for code that cannot act.

**Level labels.** `backlight_mode_name()` now returns "Low - 3s on update", "Medium - 10s on update"
and "High - until app closes" instead of bare Low/Medium/High, so the menu states what each level
does. Verified on the emulator that the longest label fits without truncation on basalt (144 px), the
narrowest screen the app targets.

**Verification.** Emulator-checked on both hardware paths: on **emery** the Backlight row opens the
Duration + Colour door, Duration cycles and wraps, the colour list marks the active tint with
"Selected", picking one updates the Colour subtitle, and both values survive a relaunch; on
**basalt** the row still cycles duration in place with no colour offered. The LED tint itself is not
visible in the emulator framebuffer and remains a hardware-only check.

## Time-to-arrival derived from the arrival string (2026-07-20)

**Milestone:** none — completes REQ-WATCH-014, which was implemented but unreachable in practice.

**Why.** The countdown was computed only from `etaEpochSeconds`, which is an *optional* rule output.
The rule engine supports it (`RuleEngine.kt`, including a duration path), but the only bundled
ruleset — `rules/bundled/google-maps/en.json` — extracts just
`maneuver / distanceMeters / primaryText / secondaryText`. So the phone never sent the epoch, the
watch's `s_eta_epoch` stayed 0, and time-to-arrival mode *always* took the fallback branch and
rendered exactly what arrival-time mode renders. The setting worked, but did nothing.

**Fix (watch-side, render-only).** The watch already receives the arrival-time string and knows the
current time, so the countdown is now derived from those when no epoch is sent. Deriving it on the
watch rather than adding a phone-side extractor means it also works with **every existing phone
build**, including v0.0.4 — no phone update, no protocol change, no ruleset change.

- New `watchapp/src/c/eta_text.{h,c}`: `eta_parse_clock_minutes()` and `eta_minutes_until()`. Pure,
  no Pebble dependencies, so they compile and are unit-tested on the host.
- `format_eta_readout` in `main.c` now resolves in three tiers: exact epoch → parsed arrival string →
  arrival string shown under "ETA". The epoch path is unchanged.
- This reads only the normalized field the phone chose to send, not notification text, so
  REQ-WATCH-001 is unaffected. Noted explicitly in the requirement.

**New test infrastructure.** `scripts/test-watchapp-unit.sh` compiles `watchapp/tests/test_*.c`
against `watchapp/src/c/<unit>.c` with the host compiler and runs them; wired into
`scripts/test-all.sh`. The watchapp was previously only verifiable in the emulator, so pure logic now
has a fast automated home. Building with `-Wall -Wextra -Werror` on the host immediately caught a
missing `<stddef.h>` that `pebble.h` had been masking.

**A bug the tests caught before it shipped.** The first parser scanned character by character, so
`"25:00"` matched the `"5:00"` inside it and reported an arrival that was never written. The scan now
consumes each digit run as a unit and rejects an out-of-range candidate outright instead of
re-scanning inside it.

**Verified.** 25 host assertions pass. On the basalt emulator, with the epoch omitted exactly as the
bundled ruleset produces: arrival 14:35 renders `IN 2:00` at 12:35, `IN 1:35` at 13:00, `IN 0:00` at
14:35, and `IN 14:45` at 23:50 (wrapping past midnight); the 12-hour string `2:35 PM` renders
`IN 2:00`; and a non-time string (`Turn right`) falls back to the "ETA" display.

**Screenshot fixture corrected.** The capture script hardcoded the arrival string as "14:35" while
computing the epoch as the pinned clock + 25 min (13:00), so the set asserted both "ETA 14:35" and
"IN 0:25" at a 12:35 clock — contradictory, and mine from the earlier ETA-coverage change. Both are
now derived from one instant in `nav_message()`, so they cannot drift; the nav shots read
"ETA 13:00" / "IN 0:25".

**Known cosmetic issue, pre-existing and not addressed:** when the arrival-time string is long and
not a clock time, it is drawn truncated in the strip's estimate slot and crowds the small label. The
strip assumes that field is short; only its length matters, so this predates this change.

## ETA display mode: arrival time vs. time to arrival (2026-07-19)

**Milestone:** post-M12 watch appearance enhancement (REQ-WATCH-014). Android build unaffected —
watch render-only change; protocol unchanged.

**Requirement implemented:** REQ-WATCH-014 — a new on-watch setting picks how the status strip
renders the arrival estimate. It defaults to the original **arrival time** ("ETA 14:35") and adds a
**time to arrival** mode ("IN 0:25") that counts down the remaining minutes until arrival.

**Design.** The phone already sends the absolute arrival time as `etaEpochSeconds`
(`PBNTN_KEY_ETA_EPOCH_SECONDS`, protocol key 7) alongside the pre-formatted arrival-time string; the
watch previously decoded only the string. The countdown is therefore computed entirely on the watch
from that epoch, so no protocol or Android change is needed — consistent with the existing render-only
settings (glyph pack, accent, units). The strip already redraws every minute (`tick_handler` on
`MINUTE_UNIT`), so the countdown updates live at no extra power cost (REQ-WATCH-008).

- `theme.{h,c}`: added `EtaMode` (`ARRIVAL` default / `DURATION`), persisted under new
  `PERSIST_KEY_ETA_MODE` (6), with `settings_eta_mode` / `settings_set_eta_mode` / `eta_mode_name`,
  mirroring the other persisted appearance settings.
- `main.c`: decode `PBNTN_KEY_ETA_EPOCH_SECONDS` into `s_eta_epoch` (0 = phone sent none). New
  `format_eta_readout` builds the strip's right-hand value+label: `DURATION` mode shows
  `H:MM` (rounded up to the next whole minute, clamped at `0:00`) with an "IN" label, falling back to
  the arrival-time string with an "ETA" label when no epoch was sent.
- `settings_window.c`: new "ETA display" row toggles the mode in place (like Invert/Units).
- `capture_screenshots.py`: row-index tuple extended to include `ROW_ETA` so it stays in sync with
  `settings_window.c`.

**Blocker cleared (2026-07-20).** The above was recorded on a host without the Pebble SDK. On an
SDK-equipped host the watchapp builds clean and REQ-WATCH-014's acceptance criteria were verified on
the basalt emulator, driving the setting with `pebble emu-button` and pinning the clock with
`pebble emu-set-time`:

- Toggling the setting switches the strip between `ETA 14:35` and an `IN` countdown.
- The countdown tracks the clock: with the arrival epoch 25 min ahead, advancing the emulator clock
  by 0 / 5 / 10 / 25 min rendered `IN 0:25`, `IN 0:20`, `IN 0:15`, `IN 0:00` — and the clamp holds
  the readout at `0:00` rather than going negative once arrival is reached.
- A navigation update carrying no arrival epoch falls back to the arrival-time string (`ETA 14:35`)
  instead of blanking the strip.

Note for future emulator work: `pebble emu-set-time` intermittently does not apply, which first made
the countdown look stuck at `IN 0:00` when the watch was in fact still on real wall-clock time. It is
the same flake `capture_screenshots.py` repairs; re-pin and confirm the rendered clock before reading
anything from a screenshot.

**Screenshot coverage.** `capture_screenshots.py` gained the `ROW_ETA` row index in the same commit
but never used it, so the set had no shot of the new mode. The script now models `eta_duration` as a
setting, injects an arrival epoch anchored to the pinned clock (so the countdown renders a stable
`IN 0:25`), adds `main-eta-time-to-arrival-*`, and scrolls the settings-menu shot far enough to show
the new row. Determinism re-verified by two consecutive basalt runs producing identical bytes.

**Spec manifest fixed.** The commit changed two protected assets (`requirements/REQ-WATCH.md`,
`spec/400-ui/WatchUI.md`) without syncing `MANIFEST.sha256.json`, so `./scripts/test-all.sh` failed
at its first step on a clean tree. Both diffs were reviewed as legitimate before the hashes were
re-recorded. REQ-WATCH-014 also said "pack selection SHALL NOT change the protocol", copy-pasted from
REQ-WATCH-012 (there are no packs in this requirement); corrected to "mode selection".

## Emulator screenshot capture (2026-07-19)

**Milestone:** none — tooling/documentation task, no product code changed.

New `watchapp/tools/capture_screenshots.py` drives the Pebble emulator to produce the reference
screenshot set in `screenshots/` (see `screenshots/README.md` for the index). Per platform it wipes
the emulator to known setting defaults, installs the `.pbw`, injects a navigation update over
AppMessage (`pebble send-app-message`), then walks the on-watch settings menu with `pebble
emu-button` presses to reach each appearance configuration before grabbing `pebble screenshot`.
Setting state is tracked in the script so the button path to each configuration is computed rather
than hardcoded; the emulator clock is pinned to 12:35 per grab so the shots are reproducible.

**Commands executed:**

```bash
./scripts/build-watchapp.sh
python3 watchapp/tools/capture_screenshots.py basalt chalk emery
```

**Output:** 63 PNGs — 21 configurations × basalt (144×168), chalk (180×180), emery (200×228).
16 navigation-screen configurations (accent colours, invert, arrow/distance swap, glyph packs,
imperial units, ETA display mode) and 5 settings screens. Colour correction left enabled, so the images match what a
real display shows rather than the raw `GColor` values.

**Defect surfaced and fixed: chalk (round) layout clipping (REQ-WATCH-013, extended).**
The capture showed the rectangular layout being applied nearly as-is on chalk — the distance text
and maneuver arrow clipped at the top corners, the road name cut off at the left edge, the settings
header running past the bezel. REQ-WATCH-013 adapted by width (`>= 200`) only, so chalk fell into
the 144-wide branch despite being round.

- **`round_inset(top, bottom, margin)`** (new, `main.c`, `PBL_ROUND` only) returns the horizontal
  inset that keeps every row of a band inside the circle: rows are chords, so the narrowest row in
  the band is whichever end is further from the vertical centre. Insets are derived from the
  geometry rather than hardcoded, so they stay correct if the layout bands move.
- **Panel** now places the arrow/distance band at the *bottom* of the panel on round (where the
  display is widest) instead of centring it, and insets it to the circle. Panel height on chalk
  78 → 92 to make room. The glyph is additionally clamped inside the content area, since a glyph
  wider than its third-of-the-width column would otherwise spill past the inset.
- **Strip and road name** inset to their own bands; the road name is centred and its box capped to
  one line on round, so `fit_font` picks a size that stays out of the bottom cap of the circle.
- **Settings headers** are centre-drawn on round (`draw_menu_header`); `menu_cell_basic_header_draw`
  is left-aligned and ran into the bezel. Note that `menu_layer_set_center_focused` is *already* the
  SDK default on `PBL_ROUND`, so no call is needed — the row layout was never the problem.
- Non-round platforms take the `#else` branches and are byte-identical: verified by re-capturing
  basalt and emery after the change and diffing the PNGs against the pre-change set.

**Defect surfaced and fixed: glyph-pack menu previews overlapped their labels (REQ-WATCH-012).**
`pack_row` passed a pack preview to `menu_cell_basic_draw` as the cell icon, but a preview is a real
maneuver glyph (48px, 64px on emery), not a menu-sized icon — it overran the icon slot and drew the
arrow straight over the pack name on every platform.

- The row is now laid out by hand: the glyph gets its own column, the name and its "Selected" marker
  are stacked beside it, and `pack_cell_height` grows the cell to fit the glyph.
- The glyph is recoloured through its 1-bit palette to the row's foreground (the same trick the
  navigation screen uses), so it reads correctly highlighted and not, on colour and on
  black-and-white watches. Foreground comes from `menu_cell_layer_is_highlighted()` — the SDK
  explicitly warns against `menu_layer_is_index_selected()` for this.
- Round keeps the SDK's focused/unfocused cell heights, whose unfocused rows (~32px) are far too
  short for the glyph; there the preview is drawn on the focused row only and the group is centred.

**Appstore assets tracked (`watchapp/store/`).** Two different provenances, worth keeping straight:

- `icon-{80,144}.png` and `splash-{144x168,180x180,200x228}.png` are **generated** by
  `watchapp/tools/gen_store_icon.py` (pure stdlib, deterministic — re-running it reproduces the
  committed bytes exactly, verified). Regenerate rather than editing them by hand.
- `screenshot-{144x168,180x180,200x228}.png` are **emulator captures** of the navigation screen, and
  therefore go stale whenever the watch layout changes. The versions found untracked predated the
  round-display fix above and still showed the clipped chalk layout; they have been refreshed from
  `screenshots/main-default-green-arrow-right-<size>.png`. Refresh them from that set (produced by
  `capture_screenshots.py`) after any layout change, so the store never advertises a fixed bug.

## Watchapp UI refinement + spec reconciliation (2026-07-16)

On-wrist follow-up after the Core Devices bring-up, driven by user feedback on a Pebble Time 2.

**Watchapp** (`watchapp/src/c/main.c`, `theme.c`, `settings_window.c`, `tools/gen_maneuver_bitmaps.py`):
- **Screen-size adaptation (REQ-WATCH-013, new).** Runtime detection (`bounds.size.w >= 200`): emery
  (Pebble Time 2, 200×228) gets larger status-strip fonts, a larger 64px maneuver arrow bundled as an
  emery-only resource (`resources/images/emery/`, wired via disjoint `targetPlatforms` in
  `package.json`), and a panel sized to hug the arrow (80px) instead of a fixed 104px that wasted
  ~20px above and below. The 144-wide models keep the compact layout; both are auto-selected.
- **Arrow-corner setting (REQ-WATCH-011, extended).** New on-watch setting: which top corner holds
  the arrow (top-right default), distance moves to the opposite corner. Persisted
  (`PERSIST_KEY_ARROW_LEFT`); menu row in `settings_window.c`.
- **Status-strip typography.** Clock and ETA at one size with an "ETA" label, vertically centred via
  per-font top-trim; distance number + stacked unit centred on the arrow line.
- Verified on the emery/basalt/diorite emulators; the panel-margin alignment measured pixel-exact
  (arrow centre = panel centre). Emulator shut down after each run.

**Android:** dashboard **version footer** (`BuildConfig.VERSION_NAME`) shipped in the same push.

**Battery-safety review (no code change).** Traced every BLE-touching path: the pipeline is fully
event-driven — no timer/alarm/WorkManager/wakelock/foreground service, the app holds no `BLUETOOTH`
permission (all radio goes through the companion), `FreshnessChecked`/`onConnectionLost` are dead
code (never dispatched). When no nav app is navigating, PebbleNTN initiates zero watch traffic. The
only amplification is the REQ-WATCH-006 relaunch during *active* navigation (below).

**Spec-driven reconciliation (this doc's companion commit).** Folded the above back into the contract:
- REQ-WATCH-011 now lists the arrow-corner setting and its acceptance includes emery; new
  REQ-WATCH-013 covers screen-size adaptation.
- **REQ-WATCH-006 amended** to reconcile a real conflict: the transport's relaunch-on-
  `FailedDifferentAppOpen` (added during bring-up) *does* re-launch the watchapp after the user
  leaves it, which the old "launch once, never steal focus" wording forbade. The companion refuses
  delivery unless our app is foreground, so the re-launch is the only way an update reaches the
  watch; the requirement and `Pebble.md` → Launch policy now carve out that update-driven re-launch
  (bounded to material state changes, never speculative/idle) instead of leaving the conflict
  implicit in code.
- `Pebble.md` gained the companion-limitation / synthesized-readiness and `companionApp`
  authorization notes; `WatchUI.md` now describes the panel/strip/arrow-corner layout and the
  large-screen adaptation.
- Updated the three protected files' hashes in `MANIFEST.sha256.json`.

> **Known stale artifact:** `docs/PebbleNTN-Consolidated-Spec.md` is a generated snapshot dated
> 2026-07-12 and already predates REQ-WATCH-011/012, REQ-DEBUG-010, REQ-RULE-014/015 and
> REQ-ANDROID-011. There is no regenerator script in the repo. It was left as the dated snapshot it
> declares itself to be rather than hand-patched; it should be regenerated from the source specs in a
> dedicated pass.

## On-device bring-up on the Core Devices Pebble app (2026-07-15)

End-to-end phone→watch delivery verified live on a Samsung SM-S916B + Pebble (Core Devices
`coredevices.coreapp` companion, PebbleKit Android 2). Three root causes found and fixed; the watch
now shows live maneuvers (`send ok -> Success`).

1. **Companion never forwards the watch's `WATCH_READY`** to third-party PebbleKit listeners (its own
   protocol runner logged our inbound packet, but our listener service was never called). Fix:
   `NavigationController` synthesizes readiness after launch (`scheduleAutonomousReady`), and
   `WatchListenerService.onAppOpened` (a lifecycle callback the companion *does* forward) triggers a
   state re-send.
2. **`send()` reported success even when nothing was transmitted.** Fix: `PebbleWatchTransport.send`
   inspects the per-watch `TransmissionResult`; empty/failed ⇒ `FAILED` (+ logging). Added
   `linkDiagnostics()` startup line (selected companion, connected watches).
3. **Root cause of the stuck "Connecting": `FailedDifferentAppOpen` on every send** — the watchapp
   was missing the `companionApp` declaration in `watchapp/package.json`, so the companion had no
   registered association between our UUID and `com.pebblentn.app` and refused to route messages to
   it (persisted through relaunch/library-install). Fix: added `companionApp.android.apps = [{package:
   com.pebblentn.app}]`; the watchapp must be reinstalled through the Core Devices app so the new
   metadata registers. Diagnosed against the working `konsumer/pebble-map-android` reference.
   `send()` also relaunches + waits ~900 ms + retries once on `FailedDifferentAppOpen` to bridge each
   session's foreground-transition window.

Also added a **Version footer** to the dashboard (`BuildConfig.VERSION_NAME`). 185+ JVM tests green.

## Current milestone

**All roadmap milestones (M0–M11) implemented.** Remaining work is hardware/human: on-device
verification, non-English rule captures, and Play submission — tracked in the checklists.

**M11 — Remote official rules** (`spec/800-roadmap/Milestones.md`) — **complete; feature OFF by
default (post-v1, requires separate approval + embedded keys)**.

> Signed HTTPS updates, compatibility checks, self-tests, atomic activation and rollback.

- **M0 — Repository and builds:** complete and verified.
- **M1 — Domain model and protocol:** complete and verified (48 tests).
- **M2 — Notification access and early filtering:** complete and verified (72 tests).
- **M11 — Remote official rules:** complete (feature off by default).
  - `SignedRuleset` envelope + `RulesetSignatureVerifier` (Ed25519, key rotation).
  - `official_ruleset` table (schema v5 + migration + test); `RuleUpdateRepository` gates activation
    behind signature → schema → embedded self-tests, activates atomically, retains last-known-good
    and supports rollback; feeds the engine's *downloaded* layer.
  - Off by default (`enabled = false`, no embedded keys, no auto-checks) per the overview.
  - **185 JVM unit tests, 0 failures**; `assembleDebug test lint` green; all validators pass.
  - Blocker: actual HTTPS fetch + on-API-31/32 Ed25519 provider are deferred until the feature is
    approved for release (recorded).
- **M10 — Release readiness:** complete.
  - Release signing from env (no secrets committed); `verifyReleaseTargetSdk` gate; `bundleRelease`
    verified locally with R8 (AAB produced, no minification breakage).
  - `docs/PRIVACY_POLICY.md` (template), `docs/PLAY_DATA_SAFETY.md` (Data Safety answers),
    `docs/RELEASE_CHECKLIST.md` (automated gates + physical-device matrix + beta checklist).
  - **Human/hardware steps** (device matrix, store submission, App Signing) are the release
    checklist's manual section — they cannot run in this environment.
- **M9 — Hardening:** complete and verified.
  - Process restoration: `navigation_state` (schema v4 + migration + test) +
    `NavigationStateRepository`; controller persists/restores the single current state.
  - Connection loss + stale state already handled by the reducer/controller (ConnectionLost,
    FreshnessChecked; staleness computed at send time — no polling, REQ-ANDROID-007).
  - Regex limits + per-run time budget (`SafeRegex`); bounded rules-per-package (500) in the engine.
  - Migration tests through v4; `docs/PRIVACY_REVIEW.md` maps every privacy boundary to its
    enforcement + test.
  - Fixed a latent bug: unit tests bootstrapped the real Application; now use a stub Application.
  - **173 JVM unit tests, 0 failures**; `assembleDebug test lint` green.
- **M8 — Export and maintainer workflow:** complete and verified.
  - `ExportBuilder` (rules-only / privacy-safe / full) + `Redactor`; `DiagnosticExporter` +
    `DiagnosticShareManager` (FileProvider + Sharesheet, temp URIs, never auto-sends); export UI
    with the exact REQ-DEBUG-007 privacy warning for full exports.
  - `tools/rule-workbench/workbench.py` CLI: inspect / validate / diff / scaffold / sanitize /
    promote / test / regression; the Python subset engine agrees with the Kotlin engine on all
    Google Maps fixtures (9/9). Wired into `test-all.sh` and `rules.yml`.
  - **169 JVM unit tests, 0 failures**; workbench regression green; `assembleDebug test lint` green.
- **M7 — Pebble integration:** complete.
  - Watch renderer (`watchapp/src/c/main.c`) + 12 generated maneuver bitmaps; READY handshake;
    NAVIGATION_UPDATE / STOPPED (exit-to-watchface) / NO_ACTIVE_NAVIGATION / COMPATIBILITY_ERROR
    states; vibrate-on-change + backlight + stale marker. `pebble build` green (5 platforms).
  - `PebbleWatchTransport` (real PebbleKit 4.0.1 impl of `WatchTransport`) + `PebbleAppMessageMapper`.
  - `NavigationController`: serializes reducer access, runs effects (launch-once, send current
    state with bounded-backoff retry, compatibility error), decodes inbound READY / REQUEST_STATE.
  - Full pipeline wired: notification → snapshot → rule engine → matched instruction →
    `NavigationController` → transport → watch.
  - **157 JVM unit tests, 0 failures**; `assembleDebug test lint` green; watch build green.
  - **Blocker (recorded):** `PebbleWatchTransport` and the end-to-end phone↔watch flow are verified
    by compilation only — no Pebble/emulator here; on-device testing is a release gate.
- **M6 — Google Maps initial rules:** complete for English.
  - `rules/bundled/google-maps/en.json` (12 rules: arrive, roundabout, u-turn, sharp/slight L+R,
    keep L+R, turn L/R, continue) — schema-valid, packaged as an app asset, active at runtime.
  - Synthetic fixtures (`rules/fixtures/google-maps.json`, provenance in the fixtures README) +
    `GoogleMapsRulesRegressionTest` runs every fixture through the engine.
  - **152 JVM unit tests, 0 failures**; `assembleDebug test lint` green; validators pass.
  - **Gap (documented):** authored from documented notification patterns, not real captures; only
    English is implemented — nl/fr/de and capture-verification remain, per the roadmap's
    "evidence supports" rule.
- **M5 — Editors and preview:** complete and verified.
  - `user_rule` table (schema v3 + migration + test); `UserRuleRepository` (CRUD, clone-to-user,
    volatile snapshot as the engine's user layer).
  - `RuleValidator` (structural + semantic, collected errors); `RulePreviewService` (rerun a
    captured event against current or candidate rules with full trace).
  - Rules screen (official / user tabs, clone, enable/disable, delete) + expert JSON editor
    (validate / canonical-format / preview-against-last-capture / save-only-if-valid);
    `RulesViewModel`. Navigation from the dashboard.
  - **150 JVM unit tests, 0 failures**; `assembleDebug test lint` green; validators pass.
- **M4 — Rule engine:** complete and verified.
  - Ruleset model + strict/canonical `RulesetCodec`; condition operators + `SafeRegex`
    (bounds + time budget); extractors + distance/duration parsers; `RuleEngine` (package
    select, enabled/locale filter, priority+layer order, short-circuit, trace).
  - Wired into `DebugCaptureProcessor`: eligible notification → snapshot → engine → debug event
    records `matchedRuleId`, extraction and trace, disposition MATCHED / CAPTURED_UNMATCHED.
    `AssetRuleRepository` loads bundled rulesets from assets (empty until M6).
  - **125 JVM unit tests, 0 failures**; `assembleDebug test lint` green; validators pass.
- **M3 — Debug capture:** complete and verified.
  - `NotificationSnapshot` (selected fields only) + `NotificationSnapshotFactory`.
  - `notification_debug_event` table (schema v2 + `MIGRATION_1_2`, migration test);
    `DebugHistoryRepository` with hashed key/tag and transactional retention (default 500;
    50/100/500/1000/unlimited).
  - Reworked processor seam: `DebugCaptureProcessor` stores eligible posts; the content builder is
    only invoked after the allowlist passes.
  - Debug history list/detail/delete UI + Navigation Compose; `DebugHistoryViewModel`.
  - `fixture-publisher` debug app posting synthetic navigation notifications (catalog entry inert
    unless installed).
  - **85 JVM unit tests, 0 failures**; both app modules assemble; `test lint` green; validators pass.

Next: on-device verification, non-English Google Maps captures, and Play submission (hardware/human steps in RELEASE_CHECKLIST.md).

### Known local limitation
Instrumented tests (`connectedDebugAndroidTest`) and manual device runs (incl. the
fixture-publisher end-to-end flow) need an emulator/device, unavailable here. The REQ-ANDROID-003
acceptance is covered locally at the unit level by `NotificationDispatcherTest` (content builder /
processor never invoked for a disabled package); the full instrumented spy runs in CI.

## Requirements in scope for M0

M0 is scaffolding; it establishes the ground for these requirements without yet implementing
their behavior:

- REQ-ANDROID-001 (platform: Kotlin, Compose M3, minSdk 31, release-verified target SDK) —
  Gradle configuration in place; CI (`android.yml`) exercises it. Compile not yet verified locally.
- Build/CI/release structure from `spec/600-security-release/BuildRelease.md`.
- Monorepo layout from `spec/200-architecture/System.md`.

## What exists after M0

```
android/                Gradle project (wrapper 8.11.1), :app module
  gradle/libs.versions.toml   version catalog (see rationale below)
  app/                  empty Compose M3 app (MainActivity placeholder, Application, theme)
watchapp/               Pebble C watchapp (builds to build/watchapp.pbw)
protocol/               placeholder (M1 generates protocol constants)
rules/                  catalog/ bundled/ fixtures/ test-cases/ (M4/M6)
tools/rule-workbench/   placeholder (M8)
scripts/                bootstrap, build-all, test-all, build-watchapp,
                        run-android-emulator, install-android-debug,
                        validate-rules(.sh + .py), validate-spec-assets.sh
.github/workflows/      android, watchapp, rules, release, codeql
docs/                   this file
```

## Dependency version selections (newest stable compatible with the Android baseline)

Policy: CLAUDE.md — pick the newest stable version compatible with the declared baseline
(minSdk 31, compileSdk 36), record it in the version catalog, and note the rationale here.

| Component | Version | Rationale |
|---|---|---|
| Gradle wrapper | 8.11.1 | Minimum Gradle required by AGP 8.9.x; current stable line. |
| Android Gradle Plugin | 8.9.1 | First AGP line that supports `compileSdk = 36` (Android 16). |
| Kotlin | 2.1.0 | Current stable; bundles the Compose compiler plugin (`kotlin.plugin.compose`). |
| KSP | 2.1.0-1.0.29 | Must track the Kotlin version; used by Room. |
| Compose BOM | 2024.12.01 | Latest stable BOM aligning Compose UI/Material3 artifacts. |
| Room | 2.6.1 | Current stable; KSP-compatible. |
| kotlinx.serialization | 1.7.3 | Current stable JSON. |
| kotlinx.coroutines | 1.9.0 | Current stable. |
| JDK | 21 | Per `spec/600-security-release/BuildRelease.md` (LTS baseline). |

If a newer stable set is available at build time and remains baseline-compatible, bump the
catalog and update this table.

## Commands executed this session

```bash
# Android build — PASSED (assembleDebug + test + lint) after installing local JDK 21 + SDK 36
source ~/.local/pebblentn-env.sh && ./android/gradlew -p android assembleDebug test lint

# Watchapp build — PASSED (5 platforms: aplite, basalt, chalk, diorite, emery -> watchapp.pbw)
cd watchapp && pebble build

# Spec asset integrity — PASSED (34 files match MANIFEST.sha256.json)
./scripts/validate-spec-assets.sh

# Ruleset schema validation — PASSED (examples/example-ruleset.json)
./scripts/validate-rules.sh

# YAML + bash syntax checks — PASSED (all workflows, all scripts)
```

## Local toolchain

Resolved the earlier "no JVM/Android toolchain" blocker by installing a local toolchain (network
was available):

- Temurin **JDK 21.0.11** at `~/.local/jdk-21.0.11+10`.
- Android SDK at `~/.local/android-sdk` — `platforms;android-36`, `build-tools;36.0.0`,
  `platform-tools`; licenses accepted.
- Env helper: `source ~/.local/pebblentn-env.sh` sets `JAVA_HOME`/`ANDROID_HOME`/`PATH`.
- `android/local.properties` (git-ignored) points Gradle at the SDK.

**M0 Android build is now verified locally:** `./gradlew assembleDebug test lint` → BUILD
SUCCESSFUL. (Fixed one real defect found this way: `BuildConfig.DEBUG` required
`buildFeatures.buildConfig = true` under AGP 8.)

## Blockers

1. **Pebble SDK build in CI is best-effort** — `watchapp.yml` installs `pebble-tool` and the SDK
   at run time. The local build passes with SDK v4.9.169; pin a maintained SDK image if the
   public distribution changes.
2. **No Pebble watch** — the phone↔watch link cannot be exercised locally. An emulator is now
   available (see "Post-M11" below) and runs the app, but it has no Bluetooth stack, so PebbleKit
   cannot reach a watch there. Instrumented tests (`connectedDebugAndroidTest`) remain unwritten.

## Next atomic task

Begin **M6 — Google Maps initial rules** (spec/500-testing/RuleMaintainerWorkflow.md, REQ-RULES):

1. Capture/derive representative Google Maps notification shapes (English first; then nl/fr/de as
   evidence supports); create sanitized fixtures with expected extraction results under
   `rules/fixtures/` and `rules/test-cases/`.
2. Author the bundled Google Maps ruleset in `rules/bundled/` (maneuvers, distance, road text)
   using the M4 operators/extractors; validate against the schema and the engine.
3. Rule regression: a JVM test (and `validate-rules.sh` extension) that runs each fixture through
   the engine and checks the expected normalized output.
4. Document coverage and known gaps.

Note: real device captures are unavailable in this environment; fixtures will be authored to match
documented Google Maps notification structure and clearly marked as synthetic where not
capture-derived (AGENTS.md — do not fabricate; record provenance).

## Notes / decisions

- Kept everything in `:app` for M1 (pure `core`/`protocol` packages have no Android imports, so a
  future `:core-model` extraction is mechanical). Revisit module split when compile coupling
  warrants it (likely around M4 rule engine).
- Authoritative protocol input lives at `protocol/protocol-definition.json` (not the
  integrity-protected `examples/` copy); `check_consistency.py` prevents drift and lets us define
  flag bits + maneuver codes the example asset does not carry.

- Modules kept minimal (`:app` only) per System.md guidance ("do not prematurely create dozens
  of modules"); `core-model` / `rule-engine` / `pebble-transport` extraction deferred until the
  boundaries reduce compile coupling (likely M1/M4).
- `fixture-publisher`, `protocol`, `tools/rule-workbench`, and `rules/*` carry placeholder READMEs
  so the committed layout matches `spec/200-architecture/System.md`; they are wired in their
  owning milestones.
- Watchapp `main.c` deliberately defines **no** protocol key/event constants — those come from the
  generated header in M1.

## Post-M11: first emulator run (2026-07-13)

Installed an Android emulator locally (`emulator` + `system-images;android-34;google_apis;x86_64`,
AVD `pebblentn-api34`) and ran the debug APK on it for the first time. This closed blocker 2 for
manual UI runs (instrumented tests still need `connectedDebugAndroidTest` to be written) and
immediately surfaced one real defect:

**PebbleKit 4.0.1 crashes the app on Android 14+.** `PebbleKit.registerReceivedDataHandler` calls
`Context.registerReceiver` without `RECEIVER_EXPORTED`/`RECEIVER_NOT_EXPORTED`, which API 34 makes a
fatal `SecurityException` for non-system broadcasts. It was thrown on a `Dispatchers.Default` worker
inside `PebbleWatchTransport.inbound`, so the process died at startup ("PebbleNTN keeps stopping").
Fixes:

1. `PebbleWatchTransport` registers the `PebbleDataReceiver` itself via
   `ContextCompat.registerReceiver(..., RECEIVER_EXPORTED)` on `Constants.INTENT_APP_RECEIVE`.
   Exported is required (the broadcast comes from the Pebble app); `PebbleDataReceiver` filters by
   our UUID, so foreign broadcasts cannot inject watch messages.
2. `NavigationController.start` now `catch`es the inbound stream: a transport failure degrades the
   watch link instead of killing the process. Regression test:
   `NavigationControllerTest.failingInboundStreamDoesNotKillTheController`.

Verified on the emulator: no crash, onboarding renders, process stays alive. The watch link itself
remains unverifiable there (no Bluetooth stack) — still a hardware step.

## M12 — watch appearance + on-watch settings (2026-07-14)

Driven by user feedback on the first on-wrist run and by the Rebble reference screenshots.

**Layout** (`watchapp/src/c/main.c`): the maneuver glyph and the distance now sit side by side in a
coloured panel (glyph = 1/3 of the width), a status strip carries the watch clock and the ETA, and
the road name gets the whole lower half. Both the distance and the road name pick the largest font
that fits (`fit_font`) instead of truncating — "12.3 km" and long street names both fit.

Two rendering bugs found and fixed on the emulator, neither of which any test would have caught:
- `graphics_draw_bitmap_in_rect` **crops** (and tiles); it does not scale. A 64px glyph drawn into a
  48px column was silently cut in half. Glyphs are now generated at 48px and drawn at their natural
  size, centred in the column.
- `gcolor_legible_over()` returns *black* over mid-brightness colours like Islamic green, which made
  the arrow black-on-green. Replaced with a perceived-luminance test.

**Themes** (`theme.c`): 16 accent colours + an invert flag, covering both target watches — Pebble
Time 2 (64 colours) and Pebble 2 Duo (black and white, where the accent list collapses to
Black/White so both polarities and their inverses stay reachable). Panel, strip and road area each
carry their own background/foreground. The glyph is recoloured at runtime by rewriting the 1-bit
palette (`memoryFormat: 1BitPalette` on every platform) — one asset serves every theme, and the
same path works on black-and-white watches.

**On-watch settings** (`settings_window.c`): SELECT opens a menu — accent colour, invert, distance
units (metric/imperial). Persisted; no phone round-trip.

**ETA** is now extracted by the bundled rules (`secondaryText` ← Google Maps' "Arrive 23:51"
subText) and rendered in the strip. The protocol already carried SECONDARY_TEXT; nothing filled it.

Verified on the basalt and diorite emulators (screenshots): all three navigation states, the
settings menu, and the black-and-white path.

**Not verified**: chalk (round) and emery (large) layouts, and the settings menu driven by a real
button press — the emulator screenshots were taken with the menu pushed programmatically.

## CI: CodeQL + Node 24 action bump (2026-07-14)

The CodeQL workflow failed on every run with *"Code scanning is not enabled for this repository"*.
The analysis ran fine (81/120 Kotlin files); only the SARIF upload failed, because the repo was
**private** and uploading to code scanning needs GitHub Advanced Security there.

**Resolved by making the repository public** (owner's decision): code scanning is free for public
repositories, so `codeql.yml` uploads natively again (`security-events: write`, no SARIF-artifact
workaround, no local error-level gate). The short-lived workaround — `upload: never` + artifact +
jq gate — is gone; see git history if it is ever needed again.

**Node 20 deprecation:** every action in every workflow was bumped to the newest major that runs on
Node 24, verified by reading each action's `action.yml` (`runs.using`) rather than assuming:

| Action | Was | Now |
|---|---|---|
| `actions/checkout` | v4 (node20) | **v7** |
| `actions/setup-java` | v4 (node20) | **v5** |
| `actions/setup-python` | v5 (node20) | **v6** |
| `actions/upload-artifact` | v4 (node20) | **v7** (note: v5 is still node20) |
| `actions/cache` | v4 (node20) | **v6** |
| `android-actions/setup-android` | v3 (node20) | **v4** |
| `github/codeql-action` | v3 (node20) | **v4** |

Release notes for the skipped majors were checked for breaking changes that affect us: none do
(checkout v7 blocks fork checkout for `pull_request_target`, which we do not use; upload-artifact v7
adds an opt-in `archive` input). All inputs in use (`name`, `path`, `key`) are unchanged. The new
majors require Actions Runner ≥ 2.327.1, which GitHub-hosted runners satisfy.

**Unverified:** these workflows cannot run locally — the bump is verified by manifest inspection and
YAML parsing only. The first CI run after this push is the real check.

## Post-push CI fixes + pre-commit hook (2026-07-14)

The first CI run after the push failed on `rules / Validate spec asset integrity`. Two real problems
came out of it, plus a third found while fixing them.

**1. Spec-asset manifest not updated.** `requirements/REQ-ANDROID.md`, `requirements/REQ-WATCH.md`
and `schemas/ruleset.schema.json` are integrity-protected by `MANIFEST.sha256.json`; adding
REQ-ANDROID-011, REQ-WATCH-011 and the rule `comment` property changed them without updating their
hashes. The mismatch is the guard working as designed. All three changes are pure additions (no
existing spec text altered); the three hashes were updated deliberately, not by blanket-regenerating
the manifest.

**2. `DistanceParser` invented distances from the ETA.** The parser treated a unit-less number as
metres and took the *first* number in the text. Rules extract distance from `combinedText`, which
includes Google Maps' `subText` — "Arrive 23:41" — so **every step with no real distance reported
"23 m" on the watch**. The unit is now mandatory: a bare number in a navigation notification is far
more often the ETA hour, a road number ("A12") or an exit number than a distance. No distance beats a
wrong one. This is the same failure mode as the ARRIVE bug and came from the same capture; it was
only caught because the rule-workbench regression started asserting the full extraction result.

**3. The Python rule-workbench had drifted from the Kotlin engine.** It ignored `expected.matched`
(so a deliberate no-match fixture read as a failure), lacked the `regexCapture` extractor, and never
emitted `primaryText`/`secondaryText`. It now mirrors `GoogleMapsRulesRegressionTest`, so both
engines are held to the same contract — which is the entire point of keeping a second implementation.
14/14 fixtures agree.

**Pre-commit hook** (`.githooks/pre-commit`, `./scripts/install-git-hooks.sh`): secret scan →
spec-asset integrity → generated-protocol check → rule schema + regression → shell/YAML/Python/JSON
syntax → Android unit tests + lint (only when `android/` is touched). Cheapest first, so the common
failures report in under a second. Verified against four deliberate breakages: an unsynced manifest
(the failure above), a staged keystore/`local.properties`, a signing password in a diff, and a rule
change that breaks the fixtures. `--no-verify` and `PEBBLENTN_SKIP_GRADLE=1` are the escape hatches.

## Release automation (2026-07-14)

**Single source of truth for the version:** `VERSION` at the repo root. It was duplicated in three
files that could silently disagree (`build.gradle.kts`, `watchapp/package.json`,
`main.c APP_VERSION_STR`) — and the phone and watch exchange their versions in the READY handshake,
so drift is not cosmetic. `scripts/version.sh` bumps/sets/verifies all of them; `--check` runs in the
pre-commit hook, `test-all.sh` and the release workflow's verify job. `versionCode` is derived from
the semver (`major*10000 + minor*100 + patch`), so it is monotonic without separate bookkeeping.

**`release.yml` (rewritten):** every push to `main` → verify (same checks as CI; nothing is published
from a broken commit) → bump patch → changelog from the commits since the last tag, grouped by
Conventional Commit type (`scripts/changelog.py`) → tag → GitHub release with `pebble-ntn.apk`,
`pebble-ntn.pbw` and `SHA256SUMS.txt`. `workflow_dispatch` allows a minor/major bump. No loop: the
bump commit is pushed with `GITHUB_TOKEN`, and GitHub does not start workflows for those pushes.

**`play-release.yml`:** the old tag-triggered signed-AAB job, now manual (`workflow_dispatch` with a
tag input). A Play upload should be a deliberate act, not a side effect of pushing to main.

**Signing caveat (deliberate, and stated in every release note):** with no keystore secrets set, the
published APK is **debug-signed**. It installs, but it is not a Play-grade artifact. Setting
`UPLOAD_KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD` switches it to a signed
release build automatically.

**Unverified:** the release workflow cannot be run locally. The version script, the changelog
generator and the YAML are verified here; the first release run is the real check.

## Comparison-driven changes (2026-07-14) — konsumer/pebble-map-android review

A review against `konsumer/pebble-map-android` (same concept: scrape nav notifications → Pebble)
produced these changes. New behaviour is recorded as requirements (see `requirements/`).

- **PebbleKit Android 2 migration (REQ-WATCH-003/004 transport).** Replaced the abandoned
  `com.getpebble:pebblekit:4.0.1` with Rebble's maintained `io.rebble.pebblekit2:client:1.2.0`.
  Outbound now uses `DefaultPebbleSender` (coroutine API); inbound arrives on a manifest-declared
  `WatchListenerService` (`BasePebbleListenerService`) and is bridged to `PebbleWatchTransport.inbound`
  via `WatchInboundBus`. This **retires the classic-PebbleKit Android 14 `registerReceiver` crash
  workaround** documented above — the maintained library registers correctly, so the manual
  `RECEIVER_EXPORTED` receiver is gone. `PebbleAppMessageMapper` now maps to
  `PebbleDictionaryItem.Int32/Text` and reads any integer width back to `Int`.
  **Unverified here:** no Android SDK / device in this environment — compilation and the phone↔watch
  handshake are gated by CI (`android.yml`) and on-device testing. Version pinned to konsumer's
  `1.2.0`; confirm the newest stable on the first green CI run.
- **Glyph packs (REQ-WATCH-012)** and **per-element debug breakdown (REQ-DEBUG-010)**,
  **per-app/language rules (REQ-RULE-015)** and **expanded distance units (REQ-RULE-014)** — see
  those requirements and the commits.
- **Icon forwarding deliberately NOT adopted.** konsumer forwards the notification's own arrow
  bitmap (via RemoteViews inflation). We keep **REQ-SEC-003** (minimal snapshot, no icon extraction)
  intact and instead ship built-in glyph packs; rationale in `README.md`.
