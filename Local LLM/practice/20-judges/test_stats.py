"""Test your functions:   python3.11 test_stats.py
Test the answer:       cd solution && python3.11 ../test_stats.py"""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path.cwd()))
from stats import bootstrap_difference, compare_labels, sign_test, wilson  # noqa: E402


class Stats(unittest.TestCase):
    def near(self, got, expected, places=3):
        self.assertAlmostEqual(got, expected, places=places)

    def test_wilson(self):
        low, high = wilson(24, 30)
        self.near(low, 0.627); self.near(high, 0.905)
        low, high = wilson(40, 40)
        self.near(low, 0.912); self.near(high, 1.0)
        self.assertEqual(wilson(0, 0), (0.0, 1.0))

    def test_sign_test(self):
        self.near(sign_test(5, 0), 0.0625)
        self.near(sign_test(0, 6), 0.03125)
        self.near(sign_test(4, 4), 1.0)
        self.near(sign_test(0, 0), 1.0)

    def test_bootstrap(self):
        a, b = [1] * 30 + [0] * 10, [1] * 20 + [0] * 20
        low, high = bootstrap_difference(a, b)
        self.assertTrue(0.10 <= low <= 0.15 and 0.35 <= high <= 0.40, (low, high))
        low, high = bootstrap_difference(a, list(reversed(b)))
        self.assertLess(low, 0.10, "the same totals, but other pairs: the interval must be wider")

    def test_labels(self):
        always_yes = compare_labels([True] * 19 + [False], [True] * 20)
        self.near(always_yes["agreement"], 0.95)
        self.assertEqual((always_yes["accepts_good"], always_yes["catches_bad"], always_yes["kappa"]), (1.0, 0.0, 0.0))
        real = compare_labels([True] * 6 + [False] * 4, [True] * 5 + [False] * 4 + [True])
        self.near(real["agreement"], 0.8); self.near(real["accepts_good"], 5 / 6); self.near(real["catches_bad"], 0.75); self.near(real["kappa"], 0.583)


if __name__ == "__main__":
    unittest.main()
