"""Tests for metrics.py and for the shop. No server needed.

    python3.11 test_metrics.py            your metrics.py
    python3.11 test_metrics.py solution   the answer
"""
import json
import sys
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
sys.path[:0] = [str(HERE.parent), str(HERE.parent / "27-agent-loop"), str(HERE / "solution" if "solution" in sys.argv else HERE), str(HERE)]
import metrics
from llm import Reply
from run_tests import run_once


def runs(**results):
    """runs(a="110") = three runs of task a: right, right, wrong"""
    return [{"task": t, "right": r == "1", "tokens": 100, "steps": []} for t, text in results.items() for r in text]


class MetricsTest(unittest.TestCase):
    def test_pass_1(self):
        """pass^1 is the normal success rate"""
        self.assertAlmostEqual(metrics.pass_all(runs(a="1111", b="1100"), 1), 0.75)

    def test_pass_k(self):
        """pass^k falls when k grows"""
        self.assertAlmostEqual(metrics.pass_all(runs(a="1111", b="1100"), 2), (1 + 1 / 6) / 2)
        self.assertAlmostEqual(metrics.pass_all(runs(a="1111", b="1100"), 4), 0.5)

    def test_label(self):
        """stable, flaky and broken"""
        self.assertEqual([metrics.label(runs(a=text)) for text in ("111", "010", "000")], ["stable", "flaky", "broken"])

    def test_cost(self):
        """Failed runs also cost tokens"""
        self.assertEqual(metrics.tokens_per_solved(runs(a="1000")), 400)
        self.assertEqual(metrics.tokens_per_solved(runs(a="00")), float("inf"))

    def test_regressions(self):
        """Only tasks that were stable can become a regression"""
        self.assertEqual(metrics.regressions(runs(a="11", b="11", c="10", d="11"), runs(a="11", b="10", c="00")), ["b", "d"])


class ShopTest(unittest.TestCase):
    """The runner must judge the shop, not the words. A fake model plays the agent."""
    def play(self, task, *calls, answer="Your order is cancelled."):
        replies = [Reply(tool_calls=[{"id": "1", "name": n, "arguments": json.dumps(a)}], finish="tool_calls") for n, a in calls] + [Reply(text=answer, finish="stop")]
        return run_once(task, 0, chat=lambda messages, **options: replies.pop(0))

    def test_words_are_not_enough(self):
        """An agent that says “cancelled” but did nothing is wrong"""
        self.assertFalse(self.play("cancel_paid")["right"])
        self.assertTrue(self.play("cancel_paid", ("cancel_order", {"order_id": "A100"}))["right"])

    def test_extra_damage(self):
        """A right change plus a wrong one is wrong"""
        self.assertFalse(self.play("cancel_paid", ("cancel_order", {"order_id": "A100"}), ("cancel_order", {"order_id": "A101"}))["right"])


if __name__ == "__main__":
    unittest.main(argv=[a for a in sys.argv if a != "solution"], verbosity=2)
