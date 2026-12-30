"""Test your rule:   python3.11 test_decide.py
Test the answer:  cd solution && python3.11 ../test_decide.py"""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path.cwd()))
from decide import RULE, decide, hard_limits  # noqa: E402

GOOD = {"licence_ok": True, "gb": 58, "smoke_ok": True, "speed": 74, "ttft": 5, "must_failed": []}


class Decide(unittest.TestCase):
    def test_limits(self):
        self.assertEqual(hard_limits(RULE, GOOD), [])
        self.assertEqual(len(hard_limits(RULE, {**GOOD, "gb": 120, "speed": 10, "must_failed": ["code-1"]})), 3)

    def test_a_limit_beats_quality(self):
        self.assertEqual(decide(RULE, {"speed": 20}, {**GOOD, "licence_ok": False}, 12, 0)[0], "keep")

    def test_quality(self):
        for better, worse, expected in [(8, 1, "replace"), (1, 8, "keep"), (5, 1, "test more"), (2, 1, "keep")]:
            self.assertEqual(decide(RULE, {"speed": 74}, GOOD, better, worse)[0], expected, f"{better} to {worse}")

    def test_speed(self):
        self.assertEqual(decide(RULE, {"speed": 30}, GOOD, 1, 1)[0], "replace")
        self.assertEqual(decide(RULE, {"speed": 30}, GOOD, 1, 3)[0], "keep", "faster, but it solved fewer cases")


if __name__ == "__main__":
    unittest.main()
