"""Test your code:     python3.11 test_prompt_builder.py
Test the answer:    cd solution && python3.11 ../test_prompt_builder.py

No server needed. The tests write each prompt as one text and compare it with the prompt of the next step."""
import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path.cwd()))
from prompt_builder import build_prompt  # noqa: E402

TOOLS = [{"type": "function", "function": {"name": name}} for name in ("run_tests", "read_file", "list_files")]
HISTORY = [{"thinking": f"thought {i} " * 30, "tool": ("read_file", "list_files")[i % 2], "arguments": {"path": f"{i}.py"},
            "result": f"result {i} " * 60} for i in range(8)]
STEPS = [build_prompt("one rule " * 100, "the task", HISTORY[:n], TOOLS, now=f"09:0{n}") for n in range(9)]


def text(step):
    """Tools first, then the messages. Most chat templates use this order."""
    messages, tools = step
    return json.dumps(tools) + "".join(json.dumps(m, sort_keys=True) for m in messages)


def shared(a, b):
    """Length of the common beginning."""
    return next((i for i, (x, y) in enumerate(zip(a, b)) if x != y), min(len(a), len(b)))


class Builder(unittest.TestCase):
    def test_nothing_is_lost(self):
        messages = json.dumps(STEPS[-1][0])
        for part in ["one rule", "the task", "09:08", *(h["result"] for h in HISTORY), *(h["thinking"] for h in HISTORY)]:
            self.assertTrue(part in messages, f"this part is missing in the last prompt: {part[:30]!r}")
        self.assertEqual({t["function"]["name"] for t in STEPS[-1][1]}, {"run_tests", "read_file", "list_files"})

    def test_tools_keep_their_order(self):
        orders = {json.dumps(tools) for _, tools in STEPS}
        self.assertEqual(len(orders), 1, "the tools change their order between steps")

    def test_rules_come_from_the_cache(self):
        self.assertGreater(shared(text(STEPS[0]), text(STEPS[1])), 900, "the rules are read again at every step")

    def test_every_step_only_adds_text(self):
        for number, (old, new) in enumerate(zip(STEPS, STEPS[1:])):
            share = shared(text(old), text(new)) / len(text(old))
            self.assertGreater(share, 0.9, f"step {number + 1} can reuse only {share:.0%} of step {number}")


if __name__ == "__main__":
    unittest.main()
