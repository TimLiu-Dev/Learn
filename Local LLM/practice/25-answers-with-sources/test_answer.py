"""Checks for answer.py. They need no model.

    python3.11 test_answer.py              your file
    python3.11 test_answer.py --solution   the answer
"""
import sys
import unittest
from pathlib import Path

if "--solution" in sys.argv:
    sys.argv.remove("--solution")
    sys.path.insert(0, str(Path(__file__).resolve().parent / "solution"))
from answer import check, prompt

PASSAGES = [
    {"id": "a.md#1", "text": "Guide > Risks\n\nThey found **175,000** exposed\nhosts."},
    {"id": "b.md#4", "text": "| n | Interval |\n|---|---|\n| 50 | 67% - 89% |"},
]


def reply(answer, *sources, found=True):
    return {"found": found, "answer": answer, "sources": [{"id": i, "quote": q} for i, q in sources]}


class AnswerTest(unittest.TestCase):
    def test_question_comes_last(self):
        text = prompt("How many?", PASSAGES)
        self.assertTrue(text.rstrip().endswith("How many?"))
        self.assertIn('<passage number="2">', text)
        self.assertNotIn("b.md#4", text, "the model gets small numbers, not long ids")

    def test_good_quote(self):
        self.assertEqual(check(reply("175,000 hosts.", ("a.md#1", "found 175,000 exposed hosts")), PASSAGES), [])

    def test_quote_from_a_table(self):
        self.assertEqual(check(reply("67% to 89%.", ("b.md#4", "50 | 67% - 89%")), PASSAGES), [])

    def test_invented_quote(self):
        self.assertEqual(len(check(reply("Safe.", ("a.md#1", "all hosts are safe")), PASSAGES)), 1)

    def test_empty_quote(self):
        self.assertEqual(len(check(reply("Safe.", ("a.md#1", " ")), PASSAGES)), 1)

    def test_unknown_passage(self):
        self.assertEqual(len(check(reply("Safe.", ("c.md#1", "hosts")), PASSAGES)), 1)

    def test_number_without_source(self):
        self.assertEqual(len(check(reply("17,000 hosts.", ("a.md#1", "175,000 exposed hosts")), PASSAGES)), 1)

    def test_no_source(self):
        self.assertEqual(len(check(reply("Many."), PASSAGES)), 1)
        self.assertEqual(check(reply("Not in the files.", found=False), PASSAGES), [])


if __name__ == "__main__":
    unittest.main()
