"""Checks for estimate.py.

    python3.11 test_estimate.py                      your code
    ANSWER=solution python3.11 test_estimate.py      the answer
"""
import os
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent / os.environ.get("ANSWER", "")))
import estimate

GPU = {"read": 10000, "write": 2000, "free_gb": 36, "kv_bytes": 147456}
CASE = {"users": 500, "per_day": 8, "prompt": 4000, "out": 500, "cached": 0, "ttft_s": 1, "tpot_ms": 25, "burst": 3}


class Estimate(unittest.TestCase):
    def test_rate(self):
        """The busiest hour of 12,000 e-mails has 0.67 per second"""
        self.assertAlmostEqual(estimate.busiest_rate(12000, 1), 0.667, places=3)

    def test_inside(self):
        """Little's law: 2 requests per second of 13.5 seconds are 27 at once"""
        self.assertAlmostEqual(estimate.inside(2, CASE), 27)

    def test_machines(self):
        """The example of the lesson: 2, 4 and 23 machines"""
        self.assertEqual([estimate.machines({**CASE, "users": n}, GPU) for n in (500, 5000, 50000)], [2, 4, 23])


if __name__ == "__main__":
    unittest.main(verbosity=2)
