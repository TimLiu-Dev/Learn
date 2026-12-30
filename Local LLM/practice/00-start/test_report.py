"""Checks for report.py.

    python test_report.py                      your code
    ANSWER=solution python test_report.py      the answer
"""
import os
import sys
import tempfile
import unittest
from pathlib import Path

HERE = Path(__file__).parent
sys.path.insert(0, str(HERE / os.environ.get("ANSWER", "")))
from report import read_runs, table


class Report(unittest.TestCase):
    def test_read(self):
        """Every line becomes a dict, and empty lines are ignored"""
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "runs.jsonl"
            path.write_text('{"model": "a", "speed": 1.5}\n\n{"model": "Grüße", "speed": null}\n', encoding="utf-8")
            self.assertEqual(read_runs(path), [{"model": "a", "speed": 1.5}, {"model": "Grüße", "speed": None}])

    def test_order(self):
        """The fastest model comes first"""
        lines = table([{"model": "slow", "speed": 9.0}, {"model": "fast", "speed": 80.0}])
        self.assertEqual([line.split()[0] for line in lines], ["fast", "slow"])

    def test_failed_run(self):
        """A failed run is not counted, and a very slow run (0.0) is"""
        lines = table([{"model": "a", "speed": None}, {"model": "a", "speed": 0.0}, {"model": "a", "speed": 4.0}])
        self.assertEqual(lines, ["a                    2.0 tokens/s   (2 runs)"])

    def test_real_file(self):
        """The file runs.jsonl gives this table"""
        self.assertEqual(table(read_runs(HERE / "runs.jsonl")), [
            "Qwen4-35B-A3B      116.7 tokens/s   (3 runs)",
            "Mistral 5 Nano      73.5 tokens/s   (3 runs)",
            "Gemma 4 31B         14.8 tokens/s   (3 runs)"])


if __name__ == "__main__":
    unittest.main(verbosity=2)
