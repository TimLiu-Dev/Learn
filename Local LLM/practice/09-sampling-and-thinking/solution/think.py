"""How long should the model think? Measure it on questions with a known number as answer.

    python think.py                  all settings
    python think.py off low          only these settings
    LLM_MODEL=... python think.py    another model

Every run adds its rows to results.json, so you can measure the settings one after another.
Delete results.json to start again.
"""
import json
import re
import statistics
import sys
import time
from pathlib import Path

sys.path.insert(0, str(next(p for p in Path(__file__).resolve().parents if p.name == "practice")))
from llm import chat

HERE = Path(__file__).resolve().parents[1]  # questions.json is one folder higher
SETTINGS = {
    "off": {"reasoning_effort": "off"},
    "low": {"reasoning_effort": "low"},
    "budget 200": {"thinking_budget": 200},
    "high": {"reasoning_effort": "high"},
}
RULE = "\nAnswer only with the final number, nothing else."


def is_right(text, answer):
    """True if the last number in the text is the answer. "1,138,712", "**57**" and "75.0" are numbers too."""
    numbers = re.findall(r"-?\d+(?:,\d{3})*(?:\.\d+)?", text)
    return bool(numbers) and float(numbers[-1].replace(",", "")) == answer


def summary(rows):
    """The share of right answers, and the median of tokens and seconds, for every setting."""
    groups = {}
    for row in rows:
        groups.setdefault(row["setting"], []).append(row)
    return {
        name: {
            "right": sum(row["right"] for row in group) / len(group),
            "tokens": statistics.median(row["tokens"] for row in group),
            "seconds": statistics.median(row["seconds"] for row in group),
        }
        for name, group in groups.items()
    }


def choose(results, target):
    """Name of the setting with the fewest tokens among those with at least `target` right answers. None if there is none."""
    good = [(r["tokens"], name) for name, r in results.items() if r["right"] >= target]
    return min(good)[1] if good else None


if __name__ == "__main__":
    questions = json.loads((HERE / "questions.json").read_text())
    saved = HERE / "results.json"
    rows = json.loads(saved.read_text()) if saved.exists() else []
    for name in sys.argv[1:] or SETTINGS:
        for q in questions:
            start = time.time()
            reply = chat(q["question"] + RULE, max_tokens=4000, **SETTINGS[name])
            rows.append({"setting": name, "right": reply.finish == "stop" and is_right(reply.text, q["answer"]),
                         "tokens": reply.usage["completion_tokens"], "seconds": time.time() - start})
            print(f"{name:12} {'right' if rows[-1]['right'] else 'WRONG'} {rows[-1]['tokens']:6} tokens  {q['question'][:60]}", flush=True)
        saved.write_text(json.dumps(rows))
    print(f"\n{'setting':12} {'right':>6} {'tokens':>8} {'seconds':>8}")
    results = summary(rows)
    for name, r in results.items():
        print(f"{name:12} {r['right']:6.0%} {r['tokens']:8.0f} {r['seconds']:8.1f}")
    print(f"\nCheapest setting with at least 90% right: {choose(results, 0.9)}")
