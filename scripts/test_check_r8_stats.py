"""Tests for check_r8_stats.py (#162)."""
import copy
import io
import json
import os
import sys
import tempfile
import unittest
import zipfile
from contextlib import redirect_stderr, redirect_stdout

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import check_r8_stats  # noqa: E402

# Shape of R8 8.13's r8.json (values from PebbleNTN 0.0.90's release bundle).
GOOD = {
    "options": {
        "isObfuscationEnabled": True,
        "isOptimizationsEnabled": True,
        "isProGuardCompatibilityModeEnabled": False,
        "isShrinkingEnabled": True,
    },
    "stats": {"noObfuscationPercentage": 3.3, "noOptimizationPercentage": 4.18, "noShrinkingPercentage": 3.36},
    "resourceOptimization": {"isOptimizedShrinkingEnabled": True},
    "version": "8.13.19",
}


class ProblemsTest(unittest.TestCase):
    def test_fully_optimized_bundle_passes(self):
        self.assertEqual([], check_r8_stats.problems(GOOD))

    def test_optimization_off_fails(self):
        r8 = copy.deepcopy(GOOD)
        r8["options"]["isOptimizationsEnabled"] = False
        self.assertEqual(1, len(check_r8_stats.problems(r8)))

    def test_proguard_compatibility_mode_fails(self):
        r8 = copy.deepcopy(GOOD)
        r8["options"]["isProGuardCompatibilityModeEnabled"] = True
        self.assertIn("isProGuardCompatibilityModeEnabled", check_r8_stats.problems(r8)[0])

    def test_resource_shrinking_off_fails(self):
        r8 = copy.deepcopy(GOOD)
        r8["resourceOptimization"]["isOptimizedShrinkingEnabled"] = False
        self.assertIn("optimizedResourceShrinking", check_r8_stats.problems(r8)[0])

    def test_broad_keep_rule_over_the_limit_fails(self):
        r8 = copy.deepcopy(GOOD)
        r8["stats"]["noOptimizationPercentage"] = 31.5
        found = check_r8_stats.problems(r8)
        self.assertEqual(1, len(found))
        self.assertIn("31.5%", found[0])

    def test_limit_is_inclusive(self):
        r8 = copy.deepcopy(GOOD)
        r8["stats"]["noShrinkingPercentage"] = check_r8_stats.MAX_PERCENT
        self.assertEqual([], check_r8_stats.problems(r8))

    def test_missing_stats_fail(self):
        r8 = copy.deepcopy(GOOD)
        del r8["stats"]
        self.assertEqual(3, len(check_r8_stats.problems(r8)))


class MainTest(unittest.TestCase):
    def bundle(self, r8):
        handle, path = tempfile.mkstemp(suffix=".aab")
        os.close(handle)
        self.addCleanup(os.remove, path)
        with zipfile.ZipFile(path, "w") as archive:
            if r8 is not None:
                archive.writestr(check_r8_stats.R8_JSON, json.dumps(r8))
        return path

    def run_main(self, *args):
        out, err = io.StringIO(), io.StringIO()
        with redirect_stdout(out), redirect_stderr(err):
            code = check_r8_stats.main(list(args))
        return code, out.getvalue(), err.getvalue()

    def test_good_bundle_exits_zero(self):
        code, out, _ = self.run_main(self.bundle(GOOD))
        self.assertEqual(0, code)
        self.assertIn("OK", out)

    def test_bad_bundle_exits_one(self):
        r8 = copy.deepcopy(GOOD)
        r8["options"]["isShrinkingEnabled"] = False
        code, _, err = self.run_main(self.bundle(r8))
        self.assertEqual(1, code)
        self.assertIn("isShrinkingEnabled", err)

    def test_max_percent_option(self):
        code, _, _ = self.run_main(self.bundle(GOOD), "--max-percent", "4")
        self.assertEqual(1, code)

    def test_bundle_without_r8_json_stops(self):
        with self.assertRaises(SystemExit) as stop:
            check_r8_stats.main([self.bundle(None)])
        self.assertIn("no BUNDLE-METADATA", str(stop.exception))


if __name__ == "__main__":
    unittest.main()
