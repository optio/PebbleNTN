#!/usr/bin/env python3
"""PebbleNTN rule-workbench — a terminal tool for rule maintainers (REQ-DEBUG-008).

Subcommands:
  inspect   <ruleset.json>                 Summarize a ruleset.
  validate  <ruleset.json>                 Validate against schemas/ruleset.schema.json.
  diff      <a.json> <b.json>              Show added/removed/changed rules by id.
  scaffold  <id> --package <pkg>           Print a new-rule JSON template.
  sanitize  <export.json> [-o out.json]    Redact a full-diagnostic export's notification text.
  promote   <rule.json> <ruleset.json>     Insert/replace a rule in a ruleset (canonical order).
  test      <ruleset.json> <fixtures.json> Run fixtures through the engine subset; report pass/fail.
  regression                               Run the bundled Google Maps ruleset against its fixtures.

NOTE: `test` uses a documented *subset* re-implementation of the rule engine (regex + the operators
and extractors used by the bundled rules) for quick local iteration. The authoritative engine is the
Kotlin RuleEngine (GoogleMapsRulesRegressionTest); keep the two in sync.
"""
from __future__ import annotations

import argparse
import datetime
import json
import re
import sys
import unicodedata
from pathlib import Path
from zoneinfo import ZoneInfo

REPO_ROOT = Path(__file__).resolve().parent.parent.parent
SCHEMA = REPO_ROOT / "schemas" / "ruleset.schema.json"

# Maneuver/structural keywords kept by sanitize (mirrors the Kotlin Redactor).
KEEP = {
    "turn", "left", "right", "slight", "slightly", "sharp", "keep", "roundabout", "exit",
    "continue", "straight", "uturn", "u", "merge", "head", "go", "north", "south", "east", "west",
    "arrive", "arriving", "destination", "onto", "on", "in", "at", "take", "the", "toward",
    "towards", "now", "km", "m", "mi", "ft", "min", "mins", "minute", "minutes", "sec", "secs",
    "s", "h", "hr", "st", "nd", "rd", "th",
}
PLACEHOLDER = "▮"


def load(path: str) -> dict:
    return json.loads(Path(path).read_text(encoding="utf-8"))


# --- inspect / validate / diff -----------------------------------------------------------------

def cmd_inspect(args) -> int:
    ruleset = load(args.ruleset)
    rules = ruleset.get("rules", [])
    print(f"rulesetVersion: {ruleset.get('rulesetVersion')}")
    print(f"publisher:      {ruleset.get('publisher')}")
    print(f"rules:          {len(rules)}")
    for rule in rules:
        maneuver = (rule.get("output", {}).get("maneuver", {}) or {}).get("value", "-")
        pkgs = ",".join(rule.get("packageNames", []))
        locales = ",".join(rule.get("locales", [])) or "*"
        print(f"  [{rule.get('priority'):>4}] {rule.get('id'):40} {locales:8} {maneuver:14} {pkgs}")
    return 0


def cmd_validate(args) -> int:
    try:
        from jsonschema import Draft202012Validator
    except ImportError:
        print("ERROR: pip install jsonschema", file=sys.stderr)
        return 2
    schema = json.loads(SCHEMA.read_text(encoding="utf-8"))
    validator = Draft202012Validator(schema)
    data = load(args.ruleset)
    errors = sorted(validator.iter_errors(data), key=lambda e: list(e.path))
    if errors:
        for err in errors:
            loc = "/".join(str(p) for p in err.path) or "<root>"
            print(f"INVALID at {loc}: {err.message}", file=sys.stderr)
        return 1
    print(f"OK ({len(data.get('rules', []))} rules)")
    return 0


def cmd_diff(args) -> int:
    a = {r["id"]: r for r in load(args.a).get("rules", [])}
    b = {r["id"]: r for r in load(args.b).get("rules", [])}
    for rid in sorted(set(a) | set(b)):
        if rid not in a:
            print(f"+ {rid}")
        elif rid not in b:
            print(f"- {rid}")
        elif a[rid] != b[rid]:
            print(f"~ {rid}")
    return 0


def cmd_scaffold(args) -> int:
    rule = {
        "id": args.id,
        "enabled": True,
        "priority": 100,
        "packageNames": [args.package],
        "locales": ["en"],
        "conditions": [{"field": "combinedText", "operator": "regex", "value": "(?i)\\bturn\\s+right\\b"}],
        "output": {
            "maneuver": {"type": "literal", "value": "RIGHT"},
            "distanceMeters": {"type": "distance", "field": "combinedText"},
            "primaryText": {"type": "firstNonEmpty", "fields": ["title", "text"]},
        },
    }
    print(json.dumps(rule, indent=2))
    return 0


# --- sanitize ----------------------------------------------------------------------------------

def redact_text(value):
    if not isinstance(value, str):
        return value
    return re.sub(r"[^\W\d_]+", lambda m: m.group(0) if m.group(0).lower() in KEEP else PLACEHOLDER, value, flags=re.UNICODE)


def cmd_sanitize(args) -> int:
    data = load(args.export)
    text_fields = ("title", "text", "subText", "bigText", "summaryText", "infoText")
    for event in data.get("events", []):
        snap = event.get("snapshot")
        if isinstance(snap, dict):
            for field in text_fields:
                if field in snap:
                    snap[field] = redact_text(snap[field])
    out = json.dumps(data, indent=2, ensure_ascii=False)
    if args.out:
        Path(args.out).write_text(out + "\n", encoding="utf-8")
        print(f"wrote {args.out}")
    else:
        print(out)
    return 0


# --- promote -----------------------------------------------------------------------------------

def cmd_promote(args) -> int:
    rule = load(args.rule)
    ruleset = load(args.ruleset)
    rules = [r for r in ruleset.get("rules", []) if r.get("id") != rule.get("id")]
    rules.append(rule)
    rules.sort(key=lambda r: (r.get("packageNames", [""])[0], -r.get("priority", 0), r.get("id", "")))
    ruleset["rules"] = rules
    print(json.dumps(ruleset, indent=2, ensure_ascii=False))
    return 0


# --- test / regression (subset engine) ---------------------------------------------------------

def custom_view_text(snap: dict):
    """Mirror NotificationSnapshot.customViewText: a custom layout's texts in order, joined (#128)."""
    texts = [t for t in (snap.get("customViewTexts") or {}).values() if t and t.strip()]
    return " ".join(texts) or None


def combined_text(snap: dict) -> str:
    parts = [snap.get(f) for f in ("title", "text", "bigText", "subText", "summaryText", "infoText")]
    parts.append(custom_view_text(snap))
    return " ".join(p for p in parts if p)


LEADING_DISTANCE = re.compile(
    r"^\s*\d+(?:[.,]\d+)?\s*(?:kilometres|kilometers|kilometre|kilometer|km|miles|mile|mi|feet|foot|ft|pi"
    r"|yards|yard|yd|metres|meters|metre|meter|m|公里|千米|公尺|米)\s*[·•|]\s*",
    re.IGNORECASE,
)


def strip_leading_distance(text: str) -> str:
    """Mirror DistanceParser.stripLeadingDistance: "70 m · Slight left" -> "Slight left" (REQ-RULE-017)."""
    return LEADING_DISTANCE.sub("", text, count=1)


def normalize_spaces(value):
    """Mirror SnapshotFields.normalizeSpaces: every Unicode space separator becomes an ASCII space."""
    if not value:
        return value
    return "".join(" " if ch != " " and unicodedata.category(ch) == "Zs" else ch for ch in value)


def field_value(snap: dict, name: str):
    if name == "combinedText":
        return normalize_spaces(combined_text(snap))
    if name == "customViewText":
        return normalize_spaces(custom_view_text(snap))
    if name.startswith("customView."):
        # A custom layout's text by its view id name (#128), as SnapshotFields resolves it.
        return normalize_spaces((snap.get("customViewTexts") or {}).get(name[len("customView."):]))
    return normalize_spaces(snap.get(name))


# --- arrival clock (mirrors ArrivalClock.kt, #134) ----------------------------------------------

CLOCK = re.compile(r"(?:(上午|下午)\s*)?(?<!\d)(\d{1,2}):(\d{2})(?!\d)(?:\s*([AaPp])\.?\s*[Mm]\.?)?")
CLOCK_GRACE_SECONDS = 60


def clock_time(match):
    """The (hour, minute) of a CLOCK match, or None when it is not a valid clock."""
    prefix, hour, minute, meridiem = match.group(1), int(match.group(2)), int(match.group(3)), match.group(4)
    if minute > 59:
        return None
    pm = meridiem.lower() == "p" if meridiem else (prefix == "下午" if prefix else None)
    if pm is not None:
        if not 1 <= hour <= 12:
            return None
        hour = hour % 12 + (12 if pm else 0)
    elif hour > 23:
        return None
    return hour, minute


def parse_clock(text):
    m = CLOCK.search(text) if text else None
    return clock_time(m) if m else None


def find_clock_text(text):
    m = CLOCK.search(text) if text else None
    return m.group(0) if m and clock_time(m) else None


def next_clock_epoch(hour_minute, now_epoch: int, zone: str) -> int:
    """Mirror ArrivalClock.nextEpochSeconds: the next time the clock shows it, with a minute's grace."""
    tz = ZoneInfo(zone)
    now = datetime.datetime.fromtimestamp(now_epoch, tz)
    hour, minute = hour_minute

    def at(day):
        # fold=0 / zoneinfo normalisation matches java.time for the times the tests use.
        local = datetime.datetime(day.year, day.month, day.day, hour, minute, tzinfo=tz)
        return int(local.timestamp())

    today = at(now.date())
    if today < now_epoch - CLOCK_GRACE_SECONDS:
        return at(now.date() + datetime.timedelta(days=1))
    return today


def eval_condition(cond: dict, snap: dict) -> bool:
    value = field_value(snap, cond["field"])
    op = cond["operator"]
    target = cond.get("value")
    if op == "exists":
        return bool(value)
    if op == "notExists":
        return not value
    if value is None:
        return False
    if op == "equals":
        return value == target
    if op == "equalsIgnoreCase":
        return value.lower() == (target or "").lower()
    if op == "contains":
        return target in value
    if op == "containsIgnoreCase":
        return (target or "").lower() in value.lower()
    if op == "startsWith":
        return value.startswith(target or "")
    if op == "endsWith":
        return value.endswith(target or "")
    if op == "in":
        return value in cond.get("values", [])
    if op == "regex":
        return re.search(target, value[:4096]) is not None
    return False


def parse_distance(text: str):
    # The unit is mandatory — see DistanceParser.kt (this must stay in lockstep with it). A bare
    # number is usually the ETA hour, a road number or an exit number, not a distance. Abbreviated
    # and spelled-out units are recognized; longer alternatives precede their prefixes.
    m = re.search(
        r"(\d+(?:[.,]\d+)?)\s*"
        r"(?:(kilometres|kilometers|kilometre|kilometer|km"
        r"|miles|mile|mi|feet|foot|ft|pi|yards|yard|yd"
        r"|metres|meters|metre|meter|m)\b|(公里|千米|公尺|米))",
        text,
        re.IGNORECASE,
    )
    if not m:
        return None
    num = float(m.group(1).replace(",", "."))
    unit = (m.group(2) or m.group(3)).lower()
    if unit in ("km", "kilometer", "kilometers", "kilometre", "kilometres", "公里", "千米"):
        meters = num * 1000
    elif unit in ("mi", "mile", "miles"):
        meters = num * 1609.344
    elif unit in ("ft", "foot", "feet", "pi"):
        meters = num * 0.3048
    elif unit in ("yd", "yard", "yards"):
        meters = num * 0.9144
    else:
        meters = num
    return max(0, round(meters))


def run_extractor(ext: dict, snap: dict):
    if ext is None:
        return None
    t = ext["type"]
    if t == "literal":
        return ext["value"]
    if t == "fieldCopy":
        return field_value(snap, ext["field"]) or None
    if t == "firstNonEmpty":
        for f in ext["fields"]:
            v = field_value(snap, f)
            if v and ext.get("stripLeadingDistance"):
                v = strip_leading_distance(v)
            if v:
                return v
        return None
    if t == "boundedJoin":
        # Mirror ExtractorRunner: the non-empty fields joined, cut to maxLength (Python counts code
        # points, Kotlin UTF-16 units; they agree for the BMP text navigation apps post).
        joined = ext.get("separator", " ").join(v for v in (field_value(snap, f) for f in ext["fields"]) if v)
        return joined[: ext.get("maxLength", 64)] or None
    if t == "distance":
        v = field_value(snap, ext["field"])
        return parse_distance(v) if v else None
    if t == "regexCapture":
        v = field_value(snap, ext["field"])
        if not v:
            return None
        m = re.search(ext["pattern"], v)
        if not m:
            return None
        try:
            return m.group(ext.get("group", 1))
        except (IndexError, re.error):
            return None
    if t == "maneuverMap":
        v = field_value(snap, ext["field"])
        mapping = ext.get("mapping", {})
        return mapping.get(v, ext.get("default"))
    if t == "arrivalClock":
        # Mirror ExtractorRunner.runArrivalClock: the clock as written, or None when unreadable.
        v = field_value(snap, ext["field"])
        if not v:
            return None
        if ext.get("pattern") is None:
            return find_clock_text(v)
        m = re.search(ext["pattern"], v)
        try:
            captured = m.group(ext.get("group", 1)) if m else None
        except (IndexError, re.error):
            return None
        captured = captured.strip() if captured else None
        return captured if captured and parse_clock(captured) else None
    return None


def run_eta(ext: dict, snap: dict, now_epoch: int, zone: str):
    """Mirror RuleEngine.eta: an arrival clock becomes the next epoch it shows; else a number or None."""
    if ext is None:
        return None
    value = run_extractor(ext, snap)
    if ext["type"] == "arrivalClock":
        hm = parse_clock(value)
        return next_clock_epoch(hm, now_epoch, zone) if hm else None
    return value if isinstance(value, int) else None


CATALOG = REPO_ROOT / "rules" / "catalog" / "navigation-apps.json"


def rule_families(catalog_path: Path = CATALOG) -> dict[str, set[str]]:
    """Package -> every package sharing its rules (#113), mirroring NavigationAppCatalog.ruleFamilies.

    An app's family is its own packages plus those of every entry whose `rulesFrom` names it.
    """
    apps = json.loads(catalog_path.read_text(encoding="utf-8")).get("apps", [])
    groups: dict[str, set[str]] = {}
    for app in apps:
        groups.setdefault(app.get("rulesFrom") or app["appId"], set()).update(app.get("packageNames", []))
    return {pkg: group for group in groups.values() for pkg in group}


def rule_applies(package: str | None, rule: dict, families: dict[str, set[str]] | None) -> bool:
    """Mirror RuleFamilies.applies: the package, or any package of its family, is listed by the rule."""
    listed = rule.get("packageNames", [])
    if package in listed:
        return True
    return any(p in listed for p in (families or {}).get(package, ()))


def evaluate(
    snap: dict,
    rules: list,
    locale: str,
    families: dict[str, set[str]] | None = None,
    now_epoch: int = 0,
    zone: str = "UTC",
):
    ordered = sorted(rules, key=lambda r: (-r.get("priority", 0), r.get("id", "")))
    for rule in ordered:
        if not rule_applies(snap.get("packageName"), rule, families):
            continue
        if not rule.get("enabled", True):
            continue
        locs = rule.get("locales", [])
        if locs and (locale or "").split("-")[0] not in locs:
            continue
        if all(eval_condition(c, snap) for c in rule.get("conditions", [])):
            out = rule.get("output", {})
            return {
                "ruleId": rule["id"],
                "maneuver": run_extractor(out.get("maneuver"), snap) or "UNKNOWN",
                "distanceMeters": run_extractor(out.get("distanceMeters"), snap),
                "primaryText": run_extractor(out.get("primaryText"), snap),
                "secondaryText": run_extractor(out.get("secondaryText"), snap),
                "stopsRemaining": as_count(run_extractor(out.get("stopsRemaining"), snap)),
                "compactText": run_extractor(out.get("compactText"), snap),
                "etaEpochSeconds": run_eta(out.get("etaEpochSeconds"), snap, now_epoch, zone),
            }
    return None


def as_count(value) -> int | None:
    """Mirror RuleEngine.asCount: a number, or the first integer in text ("5 stops" -> 5); never negative."""
    if value is None:
        return None
    if isinstance(value, (int, float)):
        return max(0, int(value))
    m = re.search(r"\d+", str(value))
    return int(m.group(0)) if m else None


def check_fixture(result: dict | None, expected: dict) -> str | None:
    """Return None when the result matches `expected`, else a short reason.

    Mirrors GoogleMapsRulesRegressionTest so the two engines are held to the same contract:
    `matched: false` asserts that *nothing* matches (a notification carrying no maneuver, such as
    "Starting navigation…", must not put an arrow on the watch), and `ruleId` pins which rule wins,
    not merely the maneuver it produced.
    """
    if not expected.get("matched", True):
        return None if result is None else f"expected no match, got {result['ruleId']}"
    if result is None:
        return "expected a match, got none"
    fields = (
        "maneuver", "distanceMeters", "primaryText", "secondaryText", "stopsRemaining", "ruleId",
        "compactText", "etaEpochSeconds",
    )
    for field in fields:
        if field in expected and result.get(field) != expected[field]:
            return f"{field}: expected {expected[field]!r}, got {result.get(field)!r}"
    # `noCompactText` / `noSecondaryText` / `noEta` assert the value is absent (#134: no street means
    # no compact form, and no arrival clock means no second line and no ETA).
    for flag, field in (("noCompactText", "compactText"), ("noSecondaryText", "secondaryText"), ("noEta", "etaEpochSeconds")):
        if expected.get(flag) and result.get(field) is not None:
            return f"{field}: expected none, got {result[field]!r}"
    # `noDistance: true` asserts the distance is absent — an omitted `distanceMeters` only means
    # "not checked", and some cards carry metres that must not be shown as the turn distance.
    if expected.get("noDistance") and result.get("distanceMeters") is not None:
        return f"distanceMeters: expected none, got {result['distanceMeters']!r}"
    # `noPrimaryText: true` asserts an empty road line (#57: never repeat the distance there).
    if expected.get("noPrimaryText") and result.get("primaryText") is not None:
        return f"primaryText: expected none, got {result['primaryText']!r}"
    return None


def run_fixtures(rules: list, fixtures: list, families: dict[str, set[str]] | None = None) -> int:
    if families is None:
        families = rule_families() if CATALOG.exists() else {}
    failures = 0
    for fx in fixtures:
        snap = dict(fx["snapshot"])
        snap["packageName"] = fx["packageName"]
        # A fixture's post time and the phone's time zone, for arrival-clock ETAs (#134).
        result = evaluate(
            snap, rules, fx.get("locale", "en"), families,
            now_epoch=fx.get("nowEpochSeconds", 0), zone=fx.get("timeZone", "UTC"),
        )
        reason = check_fixture(result, fx["expected"])
        if reason is None:
            print(f"  PASS  {fx['name']:32} -> {result}")
        else:
            failures += 1
            print(f"  FAIL  {fx['name']:32} -> {reason}")
    total = len(fixtures)
    print(f"{total - failures}/{total} passed")
    return 1 if failures else 0


def cmd_test(args) -> int:
    rules = load(args.ruleset).get("rules", [])
    fixtures = load(args.fixtures).get("fixtures", [])
    return run_fixtures(rules, fixtures)


def _regression_for(app: str) -> int:
    # Load every ruleset for the app (localized files, or a single locale-agnostic one); the engine
    # filters by each fixture's locale.
    rules = []
    for path in sorted((REPO_ROOT / "rules" / "bundled" / app).glob("*.json")):
        rules.extend(load(str(path)).get("rules", []))
    fixtures = load(str(REPO_ROOT / "rules" / "fixtures" / f"{app}.json")).get("fixtures", [])
    print(f"{app} regression:")
    return run_fixtures(rules, fixtures)


def cmd_regression(args) -> int:
    # Each bundled app with fixtures; a failure in any app fails the whole run.
    failed = 0
    for app in ("google-maps", "comaps", "organic-maps", "osmand", "vela-maps", "here-wego", "citymapper", "transit", "tomtom-go", "mapquest"):
        failed |= _regression_for(app)
    return failed


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="cmd", required=True)

    p = sub.add_parser("inspect"); p.add_argument("ruleset"); p.set_defaults(func=cmd_inspect)
    p = sub.add_parser("validate"); p.add_argument("ruleset"); p.set_defaults(func=cmd_validate)
    p = sub.add_parser("diff"); p.add_argument("a"); p.add_argument("b"); p.set_defaults(func=cmd_diff)
    p = sub.add_parser("scaffold"); p.add_argument("id"); p.add_argument("--package", required=True); p.set_defaults(func=cmd_scaffold)
    p = sub.add_parser("sanitize"); p.add_argument("export"); p.add_argument("-o", "--out"); p.set_defaults(func=cmd_sanitize)
    p = sub.add_parser("promote"); p.add_argument("rule"); p.add_argument("ruleset"); p.set_defaults(func=cmd_promote)
    p = sub.add_parser("test"); p.add_argument("ruleset"); p.add_argument("fixtures"); p.set_defaults(func=cmd_test)
    p = sub.add_parser("regression"); p.set_defaults(func=cmd_regression)

    args = parser.parse_args()
    return args.func(args)


if __name__ == "__main__":
    raise SystemExit(main())
