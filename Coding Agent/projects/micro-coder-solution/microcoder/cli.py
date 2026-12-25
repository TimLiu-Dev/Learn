"""Work on a copy of a project:  python -m microcoder.cli path/to/project "The total is wrong for an empty cart" """

import argparse
import shutil
import subprocess
import sys
from pathlib import Path

from .agent import ask_model, run_agent
from .policy import Policy
from .tools import Workspace


def approve(name: str, arguments: dict) -> bool:
    print(f"\n{name} {arguments.get('path')}")
    for key, mark in (("old", "-"), ("new", "+"), ("text", "+")):
        for line in str(arguments.get(key, "")).splitlines():
            print(f"  {mark} {line}")
    return input("Allow this change? [y/N] ").strip().lower() == "y"


def main() -> None:
    options = argparse.ArgumentParser()
    options.add_argument("project", type=Path)
    options.add_argument("task")
    options.add_argument("--yes", action="store_true", help="do not ask before each change")
    args = options.parse_args()

    copy = Path("runs") / f"{args.project.resolve().name}-work"
    if copy.exists():
        sys.exit(f"{copy} exists from an earlier run. Look at it, then remove it.")
    shutil.copytree(args.project, copy, ignore=shutil.ignore_patterns(".git", ".venv", "__pycache__", ".env"))
    result = run_agent(Workspace(copy), args.task, ask_model, Policy(ask_before_edit=not args.yes), approve=approve, log=print)
    print(f"\n{result.status}, {result.steps} steps, {result.tokens_in} tokens in, {result.tokens_out} out\n{result.answer}\n")
    subprocess.run(["git", "--no-pager", "diff", "--no-index", str(args.project), str(copy)])


if __name__ == "__main__":
    main()
