# PebbleNTN — Engineering Specification

[![Android Build](https://github.com/optio/PebbleNTN/actions/workflows/android.yml/badge.svg)](https://github.com/optio/PebbleNTN/actions/workflows/android.yml)
[![Watchapp Build](https://github.com/optio/PebbleNTN/actions/workflows/watchapp.yml/badge.svg)](https://github.com/optio/PebbleNTN/actions/workflows/watchapp.yml)
[![Release Build](https://github.com/optio/PebbleNTN/actions/workflows/release.yml/badge.svg)](https://github.com/optio/PebbleNTN/actions/workflows/release.yml)
[![CodeQL](https://github.com/optio/PebbleNTN/actions/workflows/codeql.yml/badge.svg)](https://github.com/optio/PebbleNTN/actions/workflows/codeql.yml)
![GitHub License](https://img.shields.io/github/license/optio/PebbleNTN)
[![Release](https://img.shields.io/github/v/release/optio/PebbleNTN.svg?style=flat\&color=2CB44C)](https://github.com/optio/PebbleNTN/releases/latest)
[![GitHub Downloads](https://img.shields.io/github/downloads/optio/PebbleNTN/total?color=2CB44C)](https://github.com/optio/PebbleNTN/releases)
[![GitHub Downloads Latest Release](https://img.shields.io/github/downloads/optio/PebbleNTN/latest/total)](https://github.com/optio/PebbleNTN/releases/latest)



**PebbleNTN** means **Pebble Notification To Navigation**.

Turn-by-turn directions from your phone's nav app, on your pebble.

PebbleNTN reads your navigation app's notifications and shows the next turn, distance, road, and ETA on your Pebble. No need to reach for your phone!

- Google Maps supported now, more coming soon
- MicroG Maps ([Google Maps patched for microG](https://github.com/fangkampanat/gmaps-patches)), with the Google Maps rules
- [Vela Maps](https://github.com/PimpinPumpkin/Vela) in English: turn arrow, distance, instruction and ETA (rules proposed by the #120 reporter)
- HERE WeGo: turn arrow, distance and road
- Citymapper GO in English: arrival time (step-by-step to come, #129)
- MapQuest: turn arrow, distance and road
- TomTom GO Navigation: distance and road (no arrow yet, #160)
- Transit GO: the line and the wait from its custom notification (more steps to come, #128)
- Walking and public-transit directions (Google Maps, English)
- A "Rerouting" sign instead of the old arrow while the app recalculates (Google Maps, OsmAnd, Vela Maps, HERE WeGo)
- Automatic watchapp launch when navigation starts (configurable in companion app settings)
- Accent colours, light/dark, and three arrow styles
- Metric/imperial, left- or right-hand arrow
- Write your own rules, or share logs to help add new apps

Requires the companion Android app with notification access.

Don't forget to ❤️ the [PebbleNTN App](https://apps.repebble.com/ad4971e345854b909b73b1a9)

[![](https://img.shields.io/static/v1?label=Sponsor&message=%E2%9D%A4&logo=GitHub&color=%23fe8e86)](https://github.com/sponsors/optio)

## Distribution

PebbleNTN has two parts: the **Android phone app** and the **Pebble watchapp**. The watch's
"Install the app" QR code and its About page point here.

**Android phone app** — install it from any of these sources:

- **Google Play** — coming soon on Google Play. Google Play installs and updates it for you.
- **[GitHub releases](https://github.com/optio/PebbleNTN/releases/latest)** — download
  `pebble-ntn.apk` and open it (Android asks you to allow installs from this source).
- **[F-Droid](https://f-droid.org/en/packages/com.pebblentn.app/)** — F-Droid notifies you about
  updates, usually about a day after a release.
- **[Obtainium](https://github.com/ImranR98/Obtainium)** — add this repository
  (`https://github.com/optio/PebbleNTN`); Obtainium then tracks and installs each new GitHub release.

Every source installs the same app with the same signature, so you can switch between them without
uninstalling: an update from one source installs over an install from another.

**Pebble watchapp** — install it [from the Pebble store](https://apps.repebble.com/ad4971e345854b909b73b1a9),
or download `pebble-ntn.pbw` from the [GitHub releases](https://github.com/optio/PebbleNTN/releases)
page and open it on your phone with the Pebble app.

Every successful push to `main` publishes a GitHub release (`.github/workflows/release.yml`) with
`pebble-ntn.apk`, `pebble-ntn.pbw` and `SHA256SUMS.txt`. The Google Play bundle is built separately
(`.github/workflows/play-release.yml`, see [docs/PLAY_CONSOLE.md](docs/PLAY_CONSOLE.md)).

## Watch glyphs, and why notification icons are not extracted

The watch renders maneuvers from **built-in glyph packs** (Classic, Bold, Outline; selectable and
previewable on the watch), recoloured to the watch theme. It deliberately does **not** extract the
navigation app's own arrow icon from the notification and forward it. That choice is intentional:
- **Privacy / minimal snapshot** The app reads only the documented text fields of a
  notification and never its PendingIntents or actions. Icons and custom layouts are read only on the phone, to find a turn drawable's name (#74) or a custom layout's texts (#128); no image is kept. Keeping icons out of the pipeline preserves the "no data collected" posture and the audited minimal-snapshot guarantee.
- **Store safety.** Notification-access apps are held to a high bar; not reaching into notification imagery keeps the data-handling story simple and defensible.
- **Cross-app compatibility.** Built-in glyphs render identically for every navigation app (Google
  Maps, Waze, OsmAnd, …) and every language, instead of depending on each app's private icon format. An unclassified maneuver falls back to a clear "?" glyph rather than guessing.

## Contributors

Thanks to [@ajlunis](https://github.com/ajlunis) (made auto-launch of the watchapp optional),
[@arnowelzel](https://github.com/arnowelzel) (many feature ideas that improved the app overall) and
[@L0renz00](https://github.com/L0renz00) (localization fixes for Google Maps).
