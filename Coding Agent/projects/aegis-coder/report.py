"""Milestone 7: which part was worth it? Run the same tasks without and with one part.

  python report.py run none --trials 3
  python report.py run map --trials 3               parts: none, map, compact, attempts
  python report.py compare runs/none.json runs/map.json

--tasks FOLDER uses your own tasks. They need the same files as the tasks of Micro-Coder.
"""

import argparse
import json
import math
import shutil
import tempfile
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import base
from microcoder.agent import ask_model, run_agent
from microcoder.bench import grade, summary
from microcoder.tools import Workspace, run_tests

from candidates import Candidate, best_of
from compact import Compactor, summarize
from repo_map import repo_map


def run_one(task: Path, part: str, trial: int, compact_at: int) -> dict:
    started = time.monotonic()
    with tempfile.TemporaryDirectory(prefix="report-") as temporary:

        def attempt(number: int) -> Candidate:
            ws = Workspace(Path(temporary) / str(number))
            shutil.copytree(task / "project", ws.root)
            text = (task / "task.md").read_text()
            if part == "map":
                text += f"\n\nThe most important parts of the project:\n{repo_map(ws.root, text)}"
            ask = Compactor(ask_model, summarize, compact_at) if part == "compact" else ask_model
            result = run_agent(ws, text, ask)
            # The verifier sees only what the agent could see too: the visible tests.
            return Candidate(number, result.status == "done" and run_tests(ws).status == "ok", 0, result.tokens_in + result.tokens_out, ws)

        if part == "attempts":
            chosen, made = best_of(attempt, 3)
        else:
            made = [attempt(1)]
            chosen = made[0] if made[0].passed else None
        solved = chosen is not None and grade(chosen.value, task / "hidden")
    row = {"task": task.name, "trial": trial, "solved": solved, "accepted": chosen is not None, "attempts": len(made), "tokens": sum(c.tokens for c in made), "seconds": round(time.monotonic() - started, 1)}
    print(row, flush=True)
    return row


def sign_test(better: int, worse: int) -> float:
    """How likely is a difference of at least this size, if the part changes nothing? Exact, two-sided."""
    n = better + worse
    return min(1.0, 2 * sum(math.comb(n, k) for k in range(max(better, worse), n + 1)) / 2**n) if n else 1.0


def compare(old: list[dict], new: list[dict]) -> dict:
    """Per task: solved trials with the part, minus solved trials without it."""
    def rate(rows, task):
        found = [r["solved"] for r in rows if r["task"] == task]
        return sum(found) / len(found)

    tasks = sorted({r["task"] for r in old} & {r["task"] for r in new})
    better = [t for t in tasks if rate(new, t) > rate(old, t)]
    worse = [t for t in tasks if rate(new, t) < rate(old, t)]
    return {"tasks": len(tasks), "better": better, "worse": worse, "p": round(sign_test(len(better), len(worse)), 3), "old": summary(old), "new": summary(new)}


def main() -> None:
    options = argparse.ArgumentParser()
    commands = options.add_subparsers(dest="command", required=True)
    run = commands.add_parser("run")
    run.add_argument("part", choices=["none", "map", "compact", "attempts"])
    run.add_argument("--trials", type=int, default=1)
    run.add_argument("--parallel", type=int, default=2)
    run.add_argument("--compact-at", type=int, default=6000)
    run.add_argument("--tasks", type=Path, default=base.MICRO_CODER / "tasks")
    two = commands.add_parser("compare")
    two.add_argument("old", type=Path)
    two.add_argument("new", type=Path)
    args = options.parse_args()

    if args.command == "compare":
        print(json.dumps(compare(*(json.loads(p.read_text()) for p in (args.old, args.new))), indent=1))
        return
    jobs = [(task, args.part, trial, args.compact_at) for trial in range(1, args.trials + 1) for task in sorted(args.tasks.iterdir()) if task.is_dir()]
    with ThreadPoolExecutor(args.parallel) as pool:
        rows = list(pool.map(lambda job: run_one(*job), jobs))
    Path("runs").mkdir(exist_ok=True)
    Path(f"runs/{args.part}.json").write_text(json.dumps(rows, indent=1))
    print(json.dumps(summary(rows), indent=1))


if __name__ == "__main__":
    main()
