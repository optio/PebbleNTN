# Rules JSON Contract

## Ruleset envelope

A ruleset contains:
- schema version;
- ruleset version;
- minimum app version code;
- creation timestamp;
- publisher;
- source type;
- array of rules;
- optional test vectors;
- signature metadata for downloaded official rules.

## Rule fields

Conditions and extractors read a snapshot field by name: `packageName`, `title`, `text`, `subText`, `bigText`, `summaryText`, `infoText`, `category`, `channelId`, `template`, `combinedText`, `iconDrawable` (#74), `customViewText` and `customView.<name>` (#128). `customView.<name>` is the text of the custom notification layout's text view whose id name is `<name>` (for example `customView.main_instruction`); `customViewText` joins all of them in layout order, and `combinedText` includes them last. A text view without an id name, or a repeated one, is `text<position>`. A pack that uses the custom-view fields declares `minimumAppVersionCode` 89 or later.

## Rule outputs

A rule's `output` holds extractors for `maneuver`, `distanceMeters`, `primaryText`, `secondaryText`, `etaEpochSeconds`, `stopsRemaining` and `compactText` (#134, REQ-RULE-018), in that schema order. The extractor types are `literal`, `regexCapture`, `fieldCopy`, `firstNonEmpty`, `distance`, `duration`, `maneuverMap`, `normalizeString`, `boundedJoin` and `arrivalClock` (#134, REQ-RULE-019: `field`, optional `pattern`, `group`). A pack that uses `compactText` or `arrivalClock` declares the `minimumAppVersionCode` of the release that understands them. The `maneuver` values are the names in `protocol/protocol-definition.json`; `REROUTING` (#125, REQ-WATCH-028) is for a card that says the route is being recalculated, and its pack declares `minimumAppVersionCode` 94 or later.

## Rule identifiers

IDs are lowercase ASCII kebab-case and globally stable. Updated behavior keeps the same ID when conceptually the same rule evolves. Breaking semantic replacements use a new ID and deprecate the old one.

## Canonicalization

- UTF-8;
- Unix newlines;
- two-space indentation;
- object keys emitted in schema order;
- rule arrays sorted by package, descending priority, ID;
- no insignificant numeric formats;
- canonical payload is what is signed.

## Compatibility

Unknown fields are rejected in strict official mode and preserved-but-ignored only in an explicit future-compatible import mode. Unknown operators or extractor types always fail validation.
