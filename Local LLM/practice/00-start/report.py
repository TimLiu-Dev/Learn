"""Your first program of the course: which model was fastest?

    python report.py            prints the table
    python test_report.py       runs the checks
"""
import json
from pathlib import Path

RUNS = Path(__file__).parent / "runs.jsonl"  # one JSON object in every line


def read_runs(path):
    """A list of dicts, one for each line. Empty lines are ignored."""
    raise NotImplementedError("read_runs")


def table(runs):
    """One text line for each model, the fastest first:
    "Qwen4-35B-A3B      116.7 tokens/s   (3 runs)"

    The name has 18 places, the speed 6 with one digit after the point: f"{name:18}{speed:6.1f}".
    speed is the median of the runs that did not fail (`speed` is None if a run failed).
    """
    raise NotImplementedError("table")


if __name__ == "__main__":
    print("\n".join(table(read_runs(RUNS))))
