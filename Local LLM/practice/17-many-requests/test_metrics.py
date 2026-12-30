"""Test your code:     python3.11 test_metrics.py
Test the answer:    cd solution && python3.11 ../test_metrics.py"""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path.cwd()))
from metrics import goodput, itl, percentile, throughput, tpot, ttft  # noqa: E402

# Sent at 10.0. Pieces at 10.5, 10.6 and 11.0. The last piece holds several tokens: 11 tokens in 3 pieces.
A = {"start": 10.0, "times": [10.5, 10.6, 11.0], "end": 11.0, "tokens": 11}
B = {"start": 10.0, "times": [12.0, 13.0], "end": 13.0, "tokens": 101}   # a late first token, then fast
C = {"start": 11.0, "times": [11.1, 14.0], "end": 14.0, "tokens": 11}    # a quick start, then slow


class Metrics(unittest.TestCase):
    def test_ttft(self):
        self.assertAlmostEqual(ttft(A), 0.5)
        self.assertAlmostEqual(ttft(B), 2.0)

    def test_itl_counts_gaps(self):
        for got, expected in zip(itl(A), [0.1, 0.4]):
            self.assertAlmostEqual(got, expected)
        self.assertEqual(len(itl(A)), 2)

    def test_tpot_counts_tokens_not_pieces(self):
        self.assertAlmostEqual(tpot(A), 0.05)
        self.assertEqual(tpot({"start": 0, "times": [1], "end": 1, "tokens": 1}), 0)

    def test_percentile(self):
        self.assertEqual(percentile([5, 1, 3, 2, 4], 50), 3)
        self.assertEqual(percentile(range(1, 101), 95), 95)
        self.assertEqual(percentile([7], 95), 7)

    def test_throughput_uses_the_real_time(self):
        self.assertAlmostEqual(throughput([A, B, C]), 123 / 4)

    def test_goodput_needs_both_promises(self):
        self.assertAlmostEqual(goodput([A, B, C], 1.0, 0.1), 1 / 4)
        self.assertAlmostEqual(goodput([A, B, C], 3.0, 0.1), 2 / 4)


if __name__ == "__main__":
    unittest.main()
