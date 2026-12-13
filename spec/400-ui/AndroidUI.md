# Android UI Specification

## Design language

Material 3 with subtle Pebble styling:
- monochrome or low-saturation surfaces;
- bitmap-inspired maneuver previews;
- compact status chips;
- no imitation of copyrighted third-party navigation UI;
- system dynamic color optional, with a Pebble monochrome theme available.

## Screens

### Onboarding
- product explanation;
- prominent notification-access disclosure;
- open system notification-listener settings;
- detect granted state;
- Pebble/watchapp setup guidance;
- privacy statement.

### Dashboard
- notification access status;
- watch connection/readiness;
- current navigation state;
- last eligible notification timestamp;
- active ruleset version;
- shortcuts to debug history and rules;
- a "Refresh app" recovery action that reconnects the notification listener (REQ-ANDROID-012), with an explanation of when to use it (navigation running on the phone but not reaching the watch) and a confirmation that it ran;
- when captures exist that no rule matched, a prompt to contribute those diagnostics (REQ-DEBUG-011), leading to the share-to-help screen;
- in the Updates section, first, a "Phone app version" row for every install source: the version and what installed or last updated it ("0.0.80, updated by F-Droid", "installed manually", another installer's package name, or only the version when that is unknown; REQ-ANDROID-020);
- a "Check for updates" control (always available), an opt-in "check weekly" toggle that is off by default, and, when a newer release exists, an update prompt with the available/installed versions, a download-latest action, and uninstall/reinstall guidance (REQ-ANDROID-013); outside Google Play installs, tapping that action first asks, where the Play Store works, whether to update from Google Play instead, with a "Don't ask about Google Play again" choice (REQ-ANDROID-026);
- the dashboard scrolls, so its cards and controls remain reachable as they accumulate.

### Share to help add support
- reached from the dashboard prompt when unmatched captures exist;
- lets the user choose what to share: the redacted (privacy-safe) dataset, the default, or the full dataset that keeps street names — the latter presented with the privacy explanation and a note that it is more valuable for adding missing direction/turn-word translations;
- shows the exact chosen dataset for review before sharing; nothing is sent automatically;
- shares by opening the user's email app with the chosen diagnostics attached and recipient/subject prefilled where the platform allows, truncated to the newest 10 MB if larger.

### Watch settings
- the watchapp's own settings, grouped as on the watch (REQ-ANDROID-021), with When driving for a protocol 1.4 watchapp (REQ-ANDROID-024);
- a **Directions** group after Appearance (REQ-ANDROID-025, #134): the **Directions text** row, Full or Compact, for every watchapp that sends its settings; a watchapp before protocol 1.5 has no such row, and the phone applies the choice for it;
- under each row's value, a short help line in a smaller, muted style that says what the setting changes on the watch (#139): always visible, wrapping at large font sizes, and read by TalkBack together with the row's title and value. The Directions text row's help says what Full and Compact show, so the group has no separate note; the When driving switch and speed rows have help lines too, and the When driving explanation stays under its group;
- each value list starts with a fuller explanation of the setting in two to four sentences, above the preview and the values: what it does, when it matters, its cost (battery for the backlight duration) and a default that is not obvious. A distance in it follows the watch's units;
- on the shortcut lists (Up and Down buttons, swipes, Tap) each action has a one-line description of what it does under its name; other lists show plain names. Help never names a feature the watch lacks: only the Touch and gesture rows, shown on a touch watch, speak of touch.

### Navigation Apps
- catalog apps grouped as installed/uninstalled;
- installed defined apps enabled by default on first discovery;
- per-app enable toggle;
- capture-only badge when no official rules;
- warning that capture-only does not provide navigation output;
- enable all / disable all.

### Debug History
- latest events first;
- filters: app, matched, unmatched, failed, sent;
- timestamp, source, event type and result summary;
- detail screen with raw selected fields, normalized output, trace and transport result;
- re-run using current or selected ruleset;
- create rule from event;
- export selected items;
- delete item/all.

### Rules
- tabs: bundled official, downloaded official, user;
- immutable official rule details;
- clone-to-user action;
- enable/disable user rule;
- simple editor;
- expert JSON editor;
- validation errors;
- rule priority;
- test bench and result diff.

### Settings
- automatic watchapp launch;
- return to watchface when navigation ends;
- vibrate on maneuver change;
- backlight option;
- debug retention;
- unmatched capture per app;
- remote official rule checks, hidden or disabled in initial release;
- export privacy default;
- delete all local data;
- licenses and privacy policy.

## Accessibility

All icons have semantic descriptions. Information is never conveyed by color alone. Touch targets meet Material guidance. Text supports font scaling.
