"""The answer for Lesson 0."""
import json
from pathlib import Path
from statistics import median

RUNS = Path(__file__).parent.parent / "runs.jsonl"


def read_runs(path):
    with open(path, encoding="utf-8") as file:
        return [json.loads(line) for line in file if line.strip()]


def table(runs):
    speeds = {}
    for run in runs:
        if run["speed"] is not None:
            speeds.setdefault(run["model"], []).append(run["speed"])
    ranking = sorted(speeds.items(), key=lambda item: median(item[1]), reverse=True)
    return [f"{name:18}{median(values):6.1f} tokens/s   ({len(values)} runs)" for name, values in ranking]


if __name__ == "__main__":
    print("\n".join(table(read_runs(RUNS))))
