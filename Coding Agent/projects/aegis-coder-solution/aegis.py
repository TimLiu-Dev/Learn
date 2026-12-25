"""AegisCoder.

  python aegis.py run ../micro-coder-solution/tasks/bookings/project "Two guests got the same room."
  python aegis.py resume runs/<name>        continue after a crash, or after you stopped it

Options for run: --map, --compact 60000, --yes (do not ask before each change),
--no-log (before you have written milestone 6: the run cannot continue after a crash)
"""

import argparse
import json
import shutil
import subprocess
import sys
import time
from pathlib import Path

import base  # noqa: F401
from microcoder.agent import ask_model, run_agent, run_tool
from microcoder.cli import approve
from microcoder.policy import Policy
from microcoder.tools import Workspace

from compact import Compactor, summarize
from repo_map import repo_map
from run_log import Durable, RunLog


def start(folder: Path, ask=ask_model) -> str:
    """Run or continue the run in this folder. Everything that it needs is in the folder."""
    settings = json.loads((folder / "run.json").read_text())
    durable, execute = None, run_tool
    if settings["log"]:
        log = RunLog(folder / "log.sqlite")
        durable = Durable(log, ask)
        ask, execute = durable.call_model, durable.execute

    def remembered(text: str) -> str:
        """A summary is an answer of the model too. After a restart, a new one would be another text and cost money again."""
        key = f"summary-{call_model.count + 1}"
        if durable and (saved := log.get(key, "reply")):
            return saved["text"]
        summary = summarize(text)
        if durable:
            log.add(key, "reply", {"text": summary})
        return summary

    call_model = Compactor(ask, remembered, settings["compact"]) if settings["compact"] else ask
    result = run_agent(Workspace(folder / "project"), settings["task"], call_model, Policy(ask_before_edit=not settings["yes"]), approve=approve, log=print, execute=execute)
    if settings["compact"]:
        print(f"{call_model.count} compactions")
    if durable and durable.uncertain:
        print("Interrupted during:", ", ".join(durable.uncertain))
    print(f"\n{result.status}, {result.steps} steps, {result.tokens_in} tokens in, {result.tokens_out} out\n{result.answer}\n")
    return result.status


def main() -> None:
    options = argparse.ArgumentParser()
    commands = options.add_subparsers(dest="command", required=True)
    run = commands.add_parser("run")
    run.add_argument("project", type=Path)
    run.add_argument("task")
    run.add_argument("--map", action="store_true")
    run.add_argument("--compact", type=int, default=0)
    run.add_argument("--yes", action="store_true")
    run.add_argument("--no-log", action="store_true")
    commands.add_parser("resume").add_argument("folder", type=Path)
    args = options.parse_args()

    if args.command == "resume":
        folder = args.folder
    else:
        folder = Path("runs") / time.strftime("%Y%m%d-%H%M%S")
        shutil.copytree(args.project, folder / "project", ignore=shutil.ignore_patterns(".git", ".venv", "__pycache__", ".env"))
        shutil.copytree(folder / "project", folder / "before")
        task = args.task + (f"\n\nThe most important parts of the project:\n{repo_map(folder / 'project', args.task)}" if args.map else "")
        (folder / "run.json").write_text(json.dumps({"task": task, "compact": args.compact, "yes": args.yes, "log": not args.no_log}))
        print(folder if args.no_log else f"{folder}  (to continue after a stop: python aegis.py resume {folder})")
    status = start(folder)
    subprocess.run(["git", "--no-pager", "diff", "--no-index", str(folder / "before"), str(folder / "project")])
    sys.exit(status != "done")


if __name__ == "__main__":
    main()
