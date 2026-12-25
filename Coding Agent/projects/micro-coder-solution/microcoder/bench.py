"""Milestone 6: measure the agent on tasks with hidden tests.

  python -m microcoder.bench                       all tasks, once
  python -m microcoder.bench --trials 3 slugify    one task, three times
"""

import argparse
import json
import math
import shutil
import tempfile
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from .agent import Limits, ask_model, run_agent
from .tools import Workspace, run_tests

TASKS = Path(__file__).resolve().parents[1] / "tasks"


def grade(ws: Workspace, hidden: Path) -> bool:
    """Did the agent solve the task? Delete the folder <workspace>/tests, copy the folder hidden to this place,
    and run the tests. The agent never saw the hidden tests, and its own changes in tests/ do not count.
    Copying over the old folder is not enough: a new tests/conftest.py of the agent could make every test pass."""
    # >>> your part: grade
    shutil.rmtree(ws.root / "tests", ignore_errors=True)
    shutil.copytree(hidden, ws.root / "tests")
    return run_tests(ws).status == "ok"
    # <<< end


def summary(rows: list[dict]) -> dict:
    """rows: {"task", "solved", "tokens", "seconds"}, one for each trial.

    {"trials": number of rows,
     "solve_rate": share of solved trials,
     "low", "high": the Wilson interval for solve_rate with z = 1.96 (lesson 0014),
     "every_time": number of tasks that were solved in each of their trials,
     "tasks": number of tasks,
     "tokens_per_solved": all tokens, also those of failed trials, divided by the solved trials. None without a solved trial.}
    """
    # >>> your part: summary
    n, solved, z = len(rows), sum(r["solved"] for r in rows), 1.96
    p = solved / n
    middle = (p + z * z / (2 * n)) / (1 + z * z / n)
    half = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / (1 + z * z / n)
    by_task: dict[str, list[bool]] = {}
    for row in rows:
        by_task.setdefault(row["task"], []).append(row["solved"])
    return {
        "trials": n, "solve_rate": p, "low": max(0.0, middle - half), "high": min(1.0, middle + half),
        "every_time": sum(all(v) for v in by_task.values()), "tasks": len(by_task),
        "tokens_per_solved": sum(r["tokens"] for r in rows) / solved if solved else None,
    }
    # <<< end


def run_task(name: str, trial: int, out: Path) -> dict:
    task, start = TASKS / name, time.monotonic()
    with tempfile.TemporaryDirectory(prefix="bench-") as folder:
        ws = Workspace(Path(folder) / "project")
        shutil.copytree(task / "project", ws.root)
        lines: list[str] = []
        result = run_agent(ws, (task / "task.md").read_text(), ask_model, limits=Limits(steps=20), log=lines.append)
        solved = grade(ws, task / "hidden")
    row = {"task": name, "trial": trial, "solved": solved, "status": result.status, "steps": result.steps, "tokens": result.tokens_in + result.tokens_out, "seconds": round(time.monotonic() - start, 1)}
    (out / f"{name}-{trial}.json").write_text(json.dumps(row | {"answer": result.answer, "calls": lines}, indent=1))
    print(row, flush=True)
    return row


def main() -> None:
    options = argparse.ArgumentParser()
    options.add_argument("tasks", nargs="*")
    options.add_argument("--trials", type=int, default=1)
    options.add_argument("--parallel", type=int, default=2)
    options.add_argument("--out", type=Path, default=Path("runs") / time.strftime("%Y%m%d-%H%M%S"))
    args = options.parse_args()
    args.out.mkdir(parents=True)
    names = args.tasks or sorted(p.name for p in TASKS.iterdir() if p.is_dir())
    jobs = [(name, trial) for trial in range(1, args.trials + 1) for name in names]
    with ThreadPoolExecutor(args.parallel) as pool:
        rows = list(pool.map(lambda job: run_task(*job, args.out), jobs))
    report = summary(rows)
    (args.out / "report.json").write_text(json.dumps({"summary": report, "rows": rows}, indent=1))
    print(json.dumps(report, indent=1))


if __name__ == "__main__":
    main()
