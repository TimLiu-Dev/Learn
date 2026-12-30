#!/usr/bin/env python3
"""Run your cases on one model and save every answer.

    python3.11 run_cases.py cases.jsonl --model NAME [--repeat 3] [--split dev] [--run-code]
    python3.11 run_cases.py cases.jsonl --model NAME --options '{"temperature": 0.6, "reasoning_effort": "low"}'

--run-code runs Python code that the model wrote, on your Mac, without a sandbox. Read the answers first,
or use it only for harmless tasks. Lesson 31 shows a real sandbox.
"""
import argparse
import collections
import json
import re
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))  # practice/llm.py
from check_cases import load, version
from graders import grade
from llm import LLMError, chat


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("cases")
    parser.add_argument("--model", required=True)
    parser.add_argument("--repeat", type=int, default=1)
    parser.add_argument("--split", choices=["dev", "holdout"])
    parser.add_argument("--options", type=json.loads, default={}, help="JSON that goes into every request")
    parser.add_argument("--run-code", action="store_true")
    parser.add_argument("--out", help="default: results/MODEL.jsonl")
    args = parser.parse_args()
    everything = load(args.cases)
    cases = [case for case in everything if args.split in (None, case["split"])]
    out = Path(args.out or f"results/{re.sub(r'[^A-Za-z0-9._-]+', '-', args.model)}.jsonl")
    out.parent.mkdir(parents=True, exist_ok=True)
    score = collections.defaultdict(list)
    with out.open("w", encoding="utf-8") as file:
        for case in cases:
            for run in range(1, args.repeat + 1):
                start = time.perf_counter()
                try:
                    reply = chat(case["prompt"], model=args.model, max_tokens=case.get("max_tokens", 1500), **args.options)
                except LLMError as error:
                    raise SystemExit(f"{case['id']}: {error}")
                passed, reasons = grade(reply.text, case["checks"], args.run_code)
                if reply.finish == "length":
                    reasons = ["stopped at max_tokens", *reasons]
                row = {"case": case["id"], "category": case["category"], "split": case["split"], "run": run, "passed": passed,
                       "reasons": reasons, "answer": reply.text, "finish": reply.finish,
                       "tokens": reply.usage.get("completion_tokens"), "seconds": round(time.perf_counter() - start, 2),
                       "model": args.model, "options": args.options, "cases_version": version(everything)}
                file.write(json.dumps(row, ensure_ascii=False) + "\n")
                file.flush()
                if passed is not None:
                    score[case["category"]].append(passed)
                print(f"{ {True: 'pass', False: 'FAIL', None: 'skip'}[passed]}  {case['id']:<22} {row['seconds']:>6} s  {'; '.join(reasons)[:110]}", flush=True)
    print(f"\n{args.model}, cases {version(everything)}")
    for category, results in sorted(score.items()):
        print(f"  {category:<18} {sum(results)} of {len(results)}")
    total = [result for results in score.values() for result in results]
    print(f"  {'all':<18} {sum(total)} of {len(total)}\nEvery answer: {out}")


if __name__ == "__main__":
    main()
