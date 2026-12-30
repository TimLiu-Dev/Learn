"""python3.11 test_claims.py             checks your code
python3.11 test_claims.py solution    checks the answer"""
import sys
import unittest
from pathlib import Path

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / "solution" if "solution" in sys.argv else HERE))
from claims import numbers, problems, split_tags  # noqa: E402

EVIDENCE = {"bench": {"numbers": [3, 40]}, "load": {"numbers": [186, 8]}}


class Claims(unittest.TestCase):
    def test_numbers(self):
        self.assertEqual(numbers("1,200 requests, 40% and 3.2x"), [1200, 40, 3.2])

    def test_names_are_not_numbers(self):
        self.assertEqual(numbers("Qwen4-35B at p95, 4-bit, in 2 runs."), [2])

    def test_tags(self):
        self.assertEqual(split_tags("Tested 3 models. [bench] [load]"), ("Tested 3 models.", ["bench", "load"]))

    def test_good_line(self):
        self.assertEqual(problems("3 models, 40 cases, 186 tokens/s [bench] [load]", EVIDENCE), [])

    def test_missing_proof(self):
        self.assertEqual(problems("Tested 3 models with 50 cases [bench]", EVIDENCE), ["no proof for 50"])

    def test_no_tag(self):
        self.assertEqual(problems("Expert in LLMs", EVIDENCE), ["no evidence"])

    def test_unknown_tag(self):
        self.assertEqual(problems("Fast server [gpu]", EVIDENCE), ["unknown evidence: gpu"])


if __name__ == "__main__":
    unittest.main(argv=sys.argv[:1])
