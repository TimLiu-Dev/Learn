#!/usr/bin/env python3
"""Let a model judge the notes, then compare it with your labels.

    python3.11 judge.py --model NAME --split dev        improve PROMPT with these answers
    python3.11 judge.py --model NAME --split holdout    once, when PROMPT is final
    python3.11 judge.py --model NAME --labels solution/labels-example.jsonl
"""
import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE.parent), str(Path.cwd())]  # practice/llm.py, and your stats.py
from label import ANSWERS, LABELS, read
from llm import chat
from stats import compare_labels, wilson

# Improve this text until the judge agrees with you on the dev split.
PROMPT = """Is this a good release note for the users of a shopping app? Reply with JSON.

Commit: {commit}
Note: {note}"""

SCHEMA = {"type": "json_schema", "json_schema": {"name": "verdict", "strict": True, "schema": {
    "type": "object", "properties": {"reason": {"type": "string"}, "verdict": {"enum": ["good", "bad"]}},
    "required": ["reason", "verdict"], "additionalProperties": False}}}


def ask(model, prompt, row):
    text = prompt.replace("{commit}", row["commit"]).replace("{note}", row["note"])
    reply = chat(text, model=model, max_tokens=1500, temperature=0, reasoning_effort="low", response_format=SCHEMA)
    try:
        return json.loads(reply.text)
    except ValueError:
        return {"verdict": "bad", "reason": f"the judge sent no JSON ({reply.finish})"}


def main(prompt=PROMPT):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--model", required=True, help="better not the model that wrote the notes")
    parser.add_argument("--split", choices=["dev", "holdout"], default="dev")
    parser.add_argument("--labels", type=Path, default=LABELS)
    args = parser.parse_args()
    labels = {row["id"]: row for row in read(args.labels)}
    rows = [row for row in read(ANSWERS) if row["split"] == args.split and row["id"] in labels]
    if not rows:
        raise SystemExit("No labels for these answers. Run label.py first.")
    mine, judge = [], []
    for row in rows:
        verdict = ask(args.model, prompt, row)
        mine.append(labels[row["id"]]["good"])
        judge.append(verdict["verdict"] == "good")
        if mine[-1] != judge[-1]:
            print(f"\n{row['id']}: you say {'good' if mine[-1] else 'bad'}, the judge says {verdict['verdict']}"
                  f"\n  commit: {row['commit']}\n  note:   {row['note']}\n  you:    {labels[row['id']]['reason']}\n  judge:  {verdict['reason']}", flush=True)
    result = compare_labels(mine, judge)
    good, bad = sum(mine), len(mine) - sum(mine)

    def line(name, value, n):
        if value is None:
            return f"  {name:<13} no such answers"
        low, high = wilson(value * n, n)
        return f"  {name:<13} {value:.0%} of {n}   (95% interval {low:.0%} to {high:.0%})"
    print(f"\n{args.model}, {args.split}")
    print(line("agreement", result["agreement"], len(mine)))
    print(line("accepts good", result["accepts_good"], good))
    print(line("catches bad", result["catches_bad"], bad))
    print(f"  kappa         {result['kappa']:.2f}" if result["kappa"] is not None else "  kappa         not defined")


if __name__ == "__main__":
    main()
