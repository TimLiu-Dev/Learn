"""The commands. Finished, nothing to do here.

    python -m agent_team ask "Which services use Postgres?" --id postgres
    python -m agent_team ask "..." --id mail --to ~/Desktop/report.md       asks you before it writes there
    python -m agent_team answer mail yes                                    or: no, or: "shorter please"
    python -m agent_team continue mail                                      after a crash
    python -m agent_team show mail                                          every step and its cost
    python -m agent_team eval --runs 3 [--tasks a,b]                        the team against a single agent, continues where it stopped
    python -m agent_team report                                             the table again, without a model
"""
import argparse
import json
import sys
import time
from pathlib import Path

from .budget import Trace
from .config import load
from .evaluate import evaluate, load_tasks, report
from .files import Refused
from .llm import LLMError
from .team import Team


def show(rows):
    for r in rows:
        if r["kind"] == "model":
            calls = ", ".join(f"{name}({arguments})" for name, arguments in r["calls"])
            print(f"{r['process']:>6}  {r['who']:<9} read {r['read']:>6}  wrote {r['written']:>5}  {r['seconds']:5.1f} s  {(calls or ' '.join(r['text'].split()))[:110]}")
        else:
            print(f"{r['process']:>6}  {'--- ' + r['kind']:<9} {r.get('name') or r.get('answer') or r.get('status')}")
    print(f"{sum(r['read'] + r['written'] for r in rows if r['kind'] == 'model'):,} tokens")


def main():
    parser = argparse.ArgumentParser(prog="agent_team", description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--config", default="team.toml")
    commands = parser.add_subparsers(dest="command", required=True)
    ask = commands.add_parser("ask")
    ask.add_argument("question")
    ask.add_argument("--id", default=time.strftime("run-%m%d-%H%M%S"))
    ask.add_argument("--to", help="where the report goes, default: ID.md in the output folder")
    answer = commands.add_parser("answer")
    answer.add_argument("id")
    answer.add_argument("text")
    for name in ("continue", "show"):
        commands.add_parser(name).add_argument("id")
    test = commands.add_parser("eval")
    test.add_argument("--runs", type=int, default=3)
    test.add_argument("--tasks", help="only these, with commas between them")
    for command in (test, commands.add_parser("report")):
        command.add_argument("--file", default="tasks/questions.jsonl")
    options = parser.parse_args()
    config = load(options.config)
    try:
        if options.command == "show":
            return show(Trace(config.runs / f"{options.id}.jsonl").rows())
        if options.command == "eval":
            evaluate(config, load_tasks(options.file, options.tasks), options.runs)
        if options.command in ("eval", "report"):
            return print(report(config, load_tasks(options.file)))
        team = Team(config)
        if options.command == "ask":
            print(f"run {options.id}", flush=True)
            result = team.start(options.id, options.question, options.to and Path(options.to).expanduser())
        elif options.command == "answer":
            result = team.answer(options.id, options.text)
        else:
            result = team.resume(options.id)
    except LLMError as error:
        sys.exit(f"{error}\nNothing is lost. When the server runs again: python -m agent_team continue ID")
    except (ValueError, OSError, Refused) as error:
        sys.exit(str(error))
    if result["question"]:
        print("WAITING FOR YOU", json.dumps(result["question"], indent=2, ensure_ascii=False), f'Next: python -m agent_team answer {options.id} yes|no|"your wish"', sep="\n")
    else:
        print(result["report"], "", f"{result['status']}, {result['tokens']:,} tokens, saved: {result['saved']}", sep="\n")


if __name__ == "__main__":
    main()
