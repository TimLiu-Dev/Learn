"""Checks for extract.py. No model needed.

    python test_extract.py                      your code
    ANSWER=solution python test_extract.py      the answer
"""
import json
import os
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent / os.environ.get("ANSWER", "")))
from extract import GaveUp, ask_json, check

MESSAGE = "New app icon. 10 min, easy."
GOOD = {"title": "New app icon", "quote": "10 min", "minutes": 10, "level": "easy"}


class TestCheck(unittest.TestCase):
    def test_good(self):
        self.assertEqual(check(GOOD, MESSAGE), [])
        self.assertEqual(check({**GOOD, "quote": "", "minutes": None, "level": None}, MESSAGE), [])

    def test_schema(self):
        self.assertTrue(check({**GOOD, "level": "extreme"}, MESSAGE))
        self.assertTrue(check({**GOOD, "minutes": "10"}, MESSAGE), "text is not a number")
        self.assertTrue(check({"title": "New app icon"}, MESSAGE), "missing fields must not crash the check")
        self.assertTrue(check(["not", "an", "object"], MESSAGE))
        self.assertEqual(len(check({**GOOD, "level": "extreme", "minutes": 0}, MESSAGE)), 2, "report all errors at once")

    def test_field_name_in_the_error(self):
        self.assertIn("minutes", " ".join(check({**GOOD, "minutes": 900}, MESSAGE)), "the model needs to know which field is wrong")

    def test_invented_quote(self):
        self.assertTrue(check({**GOOD, "quote": "ten minutes"}, MESSAGE))

    def test_invented_time(self):
        self.assertTrue(check({**GOOD, "quote": ""}, MESSAGE), "a number without a quote is invented")


class TestLoop(unittest.TestCase):
    def ask_with(self, *answers):
        answers, self.seen = list(answers), []

        def ask(messages):
            self.seen.append(json.loads(json.dumps(messages)))
            return answers.pop(0)
        return ask

    def test_first_try(self):
        got = ask_json(self.ask_with(json.dumps(GOOD)), [], lambda d: [])
        self.assertEqual(got, (GOOD, 1))

    def test_fence(self):
        got = ask_json(self.ask_with(f"```json\n{json.dumps(GOOD)}\n```"), [], lambda d: [])
        self.assertEqual(got, (GOOD, 1))

    def test_repair(self):
        start = [{"role": "user", "content": MESSAGE}]
        bad = json.dumps({**GOOD, "level": "extreme"})
        got = ask_json(self.ask_with("Sure!", bad, json.dumps(GOOD)), start, lambda d: check(d, MESSAGE))
        self.assertEqual(got, (GOOD, 3))
        self.assertEqual([m["role"] for m in self.seen[2]], ["user", "assistant", "user", "assistant", "user"])
        self.assertEqual(self.seen[2][3]["content"], bad, "the model must see its own bad answer")
        self.assertIn("extreme", self.seen[2][4]["content"], "the model must see the error")
        self.assertEqual(len(start), 1, "do not change the list of the caller")

    def test_gives_up(self):
        with self.assertRaises(GaveUp):
            ask_json(self.ask_with("no", "no", "no", json.dumps(GOOD)), [], lambda d: [], max_tries=3)
        self.assertEqual(len(self.seen), 3)


if __name__ == "__main__":
    unittest.main()
