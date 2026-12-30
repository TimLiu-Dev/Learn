"""Checks for think.py. No model needed.

    python test_think.py                      your code
    ANSWER=solution python test_think.py      the answer
"""
import os
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent / os.environ.get("ANSWER", "")))
from think import choose, is_right, summary


def row(setting, right, tokens, seconds):
    return {"setting": setting, "right": right, "tokens": tokens, "seconds": seconds}


class TestThink(unittest.TestCase):
    def test_last_number(self):
        for text in ("142 - 71 - 28 + 14 = **57**", "So:\n57", "57.", "The result is 57.0"):
            self.assertTrue(is_right(text, 57), text)
        self.assertFalse(is_right("57 is close, but the result is 58", 57))

    def test_big_number(self):
        self.assertTrue(is_right("3847 * 296 = 1,138,712", 1138712))
        self.assertFalse(is_right("1138712", 712))

    def test_no_number(self):
        self.assertFalse(is_right("", 57))
        self.assertFalse(is_right("I do not know.", 57))

    def test_summary(self):
        got = summary([row("off", True, 100, 1.0), row("off", False, 300, 3.0), row("off", True, 110, 1.2), row("high", True, 900, 9.0)])
        self.assertEqual(got["high"], {"right": 1.0, "tokens": 900, "seconds": 9.0})
        self.assertAlmostEqual(got["off"]["right"], 2 / 3)
        self.assertEqual((got["off"]["tokens"], got["off"]["seconds"]), (110, 1.2), "the median, not the mean")

    def test_choose(self):
        results = {"off": {"right": 0.5, "tokens": 100}, "low": {"right": 0.9, "tokens": 300}, "high": {"right": 1.0, "tokens": 900}}
        self.assertEqual(choose(results, 0.9), "low")
        self.assertEqual(choose(results, 0.95), "high")
        self.assertIsNone(choose({"off": results["off"]}, 0.9))


if __name__ == "__main__":
    unittest.main()
