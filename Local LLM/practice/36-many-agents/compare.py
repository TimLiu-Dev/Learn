"""One agent against a team, on the same tasks with the same model.

    cd practice/36-many-agents
    python3.11 compare.py --runs 3              your team.py
    python3.11 compare.py --runs 3 --solution   the answer

Every run is one line in results.jsonl.
"""
import argparse
import json
import statistics
import sys
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
sys.path[:0] = [str(HERE.parent), str(HERE.parent / "27-agent-loop"), str(HERE / "solution" if "--solution" in sys.argv else HERE), str(HERE)]
from agent import Limits, run_agent
from llm import chat
from office import file_tools, is_right, make_task
from team import run_team

LIMITS = Limits(turns=20, tokens=400_000, seconds=240, reply_tokens=4000)


def quick(messages, **options):
    return chat(messages, chat_template_kwargs={"enable_thinking": False}, temperature=0.6, **options)


def single(question, files, chat, limits):
    return run_agent(question, file_tools(files), chat, limits)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--runs", type=int, default=3)
    parser.add_argument("--kind", choices=["breadth", "chain", "both"], default="both")
    parser.add_argument("--first", type=int, default=0, help="number of the first task")
    parser.add_argument("--solution", action="store_true")
    options = parser.parse_args()
    kinds = ["breadth", "chain"] if options.kind == "both" else [options.kind]
    for kind in kinds:
        for name, system in [("one agent", single), ("team", run_team)]:
            rows = []
            for seed in range(options.first, options.first + options.runs):
                question, files, answer = make_task(kind, seed)
                start = time.monotonic()
                result = system(question, files, quick, LIMITS)
                calls = [s for s in result.steps if s["kind"] == "model"]
                rows.append({"kind": kind, "system": name, "seed": seed, "right": is_right(result.answer, answer), "status": result.status, "calls": len(calls),
                             "read": sum(s["read"] for s in calls), "written": sum(s["written"] for s in calls), "seconds": round(time.monotonic() - start, 1),
                             "largest": max(s["read"] for s in calls), "answer": result.answer[-120:], "expected": sorted(answer)})
                with open(HERE / "results.jsonl", "a") as file:
                    file.write(json.dumps(rows[-1]) + "\n")
            middle = lambda key: statistics.median(r[key] for r in rows)
            print(f"{kind:8} {name:10} right {sum(r['right'] for r in rows)}/{len(rows)}  calls {middle('calls'):.0f}  read {middle('read'):,.0f}  written {middle('written'):,.0f}  largest prompt {middle('largest'):,.0f}  {middle('seconds'):.1f} s")
