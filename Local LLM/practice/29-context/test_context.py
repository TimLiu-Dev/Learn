"""Tests for the context window. No server needed.

    python3.11 practice/29-context/test_context.py            your version
    python3.11 practice/29-context/test_context.py solution   the finished version
"""
import copy
import sys
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE / "solution" if sys.argv[1:] == ["solution"] else HERE))
del sys.argv[1:]

from context import ContextFull, Window, estimate


def history(results, size=2000):
    messages = [{"role": "system", "content": "rules"}, {"role": "user", "content": "task"}]
    for n in range(results):
        messages.append({"role": "assistant", "content": "", "tool_calls": [
            {"id": f"c{n}", "type": "function", "function": {"name": "read_file", "arguments": f'{{"path": "{n}.md"}}'}}]})
        messages.append({"role": "tool", "tool_call_id": f"c{n}", "content": f"file {n} " + "x" * size})
    return messages


def full(messages):
    return [m["tool_call_id"] for m in messages if m["role"] == "tool" and "xxx" in m["content"]]


class ContextWindow(unittest.TestCase):
    def test_small_history_is_not_changed(self):
        messages = history(3)
        self.assertEqual(Window(None, limit=8000).shorten(messages), messages)

    def test_oldest_results_go_first(self):
        window = Window(None, limit=4000, start=0.75, goal=0.4, keep=2)
        out = window.shorten(history(6))
        self.assertLessEqual(estimate(out), 1600)
        self.assertEqual(full(out), ["c4", "c5"])
        self.assertIn('read_file({"path": "0.md"})', out[3]["content"], "the placeholder must say how to get the result back")

    def test_system_task_and_calls_stay(self):
        messages = history(6)
        out = Window(None, limit=4000).shorten(messages)
        self.assertEqual([m["role"] for m in out], [m["role"] for m in messages])
        self.assertEqual(out[:3], messages[:3])

    def test_the_list_of_the_loop_is_not_changed(self):
        messages = history(6)
        before = copy.deepcopy(messages)
        Window(None, limit=4000).shorten(messages)
        self.assertEqual(messages, before)

    def test_removed_stays_removed(self):
        """Between two cleanings the beginning of the prompt must be equal, or the cache is lost."""
        window = Window(None, limit=4000)
        first = window.shorten(history(6))
        second = window.shorten(history(7))
        self.assertEqual(second[:len(first)], first)
        self.assertEqual(window.cleanings, 1)

    def test_newest_results_stay_even_if_it_does_not_fit(self):
        window = Window(lambda messages, **options: "reply", limit=500, keep=2)
        self.assertEqual(full(window.shorten(history(4))), ["c2", "c3"])
        with self.assertRaises(ContextFull):
            window(history(4))


if __name__ == "__main__":
    unittest.main()
