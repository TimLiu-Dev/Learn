"""Checks for check_template.py.

    python test_check_template.py                      your code
    ANSWER=solution python test_check_template.py      the answer
"""
import os
import sys
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE / os.environ.get("ANSWER", "")))
from check_template import load, problems


def found(name, end="<|im_end|>"):
    return problems(load(HERE / "templates" / name), end)


class TestProblems(unittest.TestCase):
    def test_good(self):
        self.assertEqual(found("good-chatml.jinja"), [])
        self.assertEqual(found("good-turns.jinja", "<end_of_turn>"), [], "another format can be right too: do not look for fixed words")

    def test_generation_prompt(self):
        self.assertEqual(len(found("broken-1.jinja")), 1)

    def test_message_not_closed(self):
        self.assertEqual(len(found("broken-2.jinja")), 1)

    def test_lost_system_message(self):
        self.assertEqual(len(found("broken-3.jinja")), 1)

    def test_spaces(self):
        self.assertGreaterEqual(len(found("broken-4.jinja")), 1)

    def test_old_text_changes(self):
        self.assertEqual(len(found("broken-5.jinja")), 1)

    def test_order(self):
        def reverse(messages, add_generation_prompt=False):
            text = "".join(f"<{m['role']}>{m['content']}<|im_end|>" for m in reversed(messages))
            return text + ("<assistant>" if add_generation_prompt else "")
        self.assertTrue(problems(reverse, "<|im_end|>"))


if __name__ == "__main__":
    unittest.main()
