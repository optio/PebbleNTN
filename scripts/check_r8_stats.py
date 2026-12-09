#!/usr/bin/env python3
"""Fail when a release bundle is not fully optimized by R8 (#162).

Google Play reads ``BUNDLE-METADATA/com.android.tools/r8.json`` from the uploaded bundle for its
DEX code optimization metrics (Android vitals). This check reads the same file and fails when R8
optimization, shrinking, obfuscation or optimized resource shrinking is off, when R8 runs in
ProGuard compatibility mode, or when the share of code R8 may not optimize, shrink or obfuscate
goes above MAX_PERCENT: a library adding a broad keep rule would show here before Play flags it.
Play's own minimum is 25% (an app with more than 10 MB of DEX); ours is stricter on purpose.

Usage: check_r8_stats.py <app-release.aab> [--max-percent N]
"""
from __future__ import annotations

import argparse
import json
import sys
import zipfile

R8_JSON = "BUNDLE-METADATA/com.android.tools/r8.json"
MAX_PERCENT = 10.0

REQUIRED_OPTIONS = {
    "isOptimizationsEnabled": True,
    "isShrinkingEnabled": True,
    "isObfuscationEnabled": True,
    "isProGuardCompatibilityModeEnabled": False,
}

STATS = {
    "noOptimizationPercentage": "optimization",
    "noShrinkingPercentage": "shrinking",
    "noObfuscationPercentage": "obfuscation",
}


def problems(r8: dict, max_percent: float = MAX_PERCENT) -> list[str]:
    """Every reason [r8] (the parsed r8.json) is not fully optimized; empty when it is."""
    found = []
    options = r8.get("options", {})
    for key, wanted in REQUIRED_OPTIONS.items():
        if options.get(key) is not wanted:
            found.append(f"options.{key} is {options.get(key)!r}, expected {wanted!r}")
    if r8.get("resourceOptimization", {}).get("isOptimizedShrinkingEnabled") is not True:
        found.append("optimized resource shrinking is off (android.r8.optimizedResourceShrinking=true)")
    stats = r8.get("stats", {})
    for key, name in STATS.items():
        value = stats.get(key)
        if not isinstance(value, (int, float)):
            found.append(f"stats.{key} is missing")
        elif value > max_percent:
            found.append(f"{value}% of the code is not {name}-eligible (max {max_percent}%): look for broad keep rules")
    return found


def read_r8_json(bundle: str) -> dict:
    with zipfile.ZipFile(bundle) as archive:
        try:
            return json.loads(archive.read(R8_JSON))
        except KeyError:
            raise SystemExit(f"{bundle}: no {R8_JSON}; was the bundle built with R8 (isMinifyEnabled)?")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("bundle", help="release .aab")
    parser.add_argument("--max-percent", type=float, default=MAX_PERCENT)
    args = parser.parse_args(argv)
    r8 = read_r8_json(args.bundle)
    stats = r8.get("stats", {})
    print(
        f"R8 {r8.get('version', '?')}: not optimized {stats.get('noOptimizationPercentage')}%, "
        f"not shrunk {stats.get('noShrinkingPercentage')}%, not obfuscated {stats.get('noObfuscationPercentage')}%"
    )
    found = problems(r8, args.max_percent)
    for problem in found:
        print(f"FAIL {problem}", file=sys.stderr)
    if not found:
        print("OK   release bundle is fully optimized by R8")
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main())
