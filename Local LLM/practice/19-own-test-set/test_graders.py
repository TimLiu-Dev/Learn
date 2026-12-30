"""Test your graders:   python3.11 test_graders.py
Test the answer:     cd solution && python3.11 ../test_graders.py"""
import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path.cwd()))
from graders import check_json, grade, last_number  # noqa: E402

CASES = Path(__file__).resolve().parent / "example-cases.jsonl"


class Graders(unittest.TestCase):
    def test_last_number(self):
        self.assertEqual(last_number("28.6875 GB, rounded 28.7"), 28.7)
        self.assertEqual(last_number("Total: 1,250.50 EUR"), 1250.5)
        self.assertEqual(last_number("-3 degrees."), -3)
        self.assertIsNone(last_number("no idea"))

    def test_json(self):
        self.assertIsNone(check_json('{"line": 88, "extra": 1}', {"line": 88}))
        self.assertIsNone(check_json('Here it is:\n```json\n{"line": 88}\n```', {"line": 88}))
        for bad in ('{"line": "88"}', "{}", "[88]", "line 88"):
            self.assertIsInstance(check_json(bad, {"line": 88}), str, bad)

    def test_all_checks_must_pass(self):
        checks = [{"type": "contains", "value": ["4471"]}, {"type": "max_words", "value": 3}]
        self.assertEqual(grade("Ticket 4471", checks), (True, []))
        passed, reasons = grade("one two three four", checks)
        self.assertIs(passed, False)
        self.assertEqual(len(reasons), 2, "report every reason, not only the first")

    def test_thinking_does_not_count(self):
        self.assertIs(grade("<think>maybe 7</think>8", [{"type": "exact", "value": "8"}])[0], True)
        self.assertEqual(grade("<think>8</think>", [{"type": "not_contains", "value": ["x"]}]), (False, ["empty answer"]))

    def test_code_needs_permission(self):
        checks = [{"type": "python", "value": "assert f() == 1"}]
        self.assertIsNone(grade("def f(): return 1", checks)[0])
        self.assertIs(grade("```python\ndef f(): return 1\n```", checks, run_code=True)[0], True)
        self.assertIs(grade("```python\ndef f(): return 2\n```", checks, run_code=True)[0], False)

    def test_good_answers_pass(self):
        for line in CASES.read_text(encoding="utf-8").splitlines():
            case = json.loads(line)
            passed, reasons = grade(case["good_answer"], case["checks"], run_code=True)
            self.assertIs(passed, True, f"{case['id']}: {reasons}")


if __name__ == "__main__":
    unittest.main()
