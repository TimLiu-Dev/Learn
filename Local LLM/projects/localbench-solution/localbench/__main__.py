"""The command line. Read this file first: it shows how the parts work together."""
import argparse
import os
import signal
from pathlib import Path

from . import __version__, config, quality, report, runner, store
from .client import RequestFailed, models


def check(settings):
    """Test the file, the cases and the servers without measuring anything."""
    problems = 0
    if settings.plan.cases:
        cases = quality.load_cases(settings.folder / settings.plan.cases)
        print(f"cases: {len(cases)}, version {quality.version(cases)}")
    for target in settings.targets:
        try:
            found = target.model in models(target)
            print(f"{target.name}: {'ready' if found else 'the server answers, but this model is not there: ' + target.model}")
        except RequestFailed as error:
            found = False
            print(f"{target.name}: no answer. {error}")
        problems += not found
    return problems


def stop_now(*_):
    """Ctrl-C: leave at once, also while parallel requests are running. A line that is cut here does no harm (store.py)."""
    print("\nStopped. Finished jobs are saved: start the same command again to continue.", flush=True)
    os._exit(130)


def main(arguments=None):
    parser = argparse.ArgumentParser(prog="localbench", description="Measure speed and quality of language models on your own machines.")
    parser.add_argument("--version", action="version", version=__version__)
    commands = parser.add_subparsers(dest="command", required=True)
    for name, text in (("check", "test the config, the cases and the servers"), ("run", "measure; continues where it stopped")):
        command = commands.add_parser(name, help=text)
        command.add_argument("config")
        if name == "run":
            command.add_argument("--out", default="results/results.jsonl")
            command.add_argument("--only", choices=["speed", "parallel", "quality"])
    command = commands.add_parser("report", help="write report.md and report.html")
    command.add_argument("results")
    command.add_argument("--out", default="report", help="folder")
    args = parser.parse_args(arguments)
    try:
        if args.command == "check":
            return min(check(config.load(args.config)), 1)
        if args.command == "run":
            signal.signal(signal.SIGINT, stop_now)
            problems = runner.run(config.load(args.config), args.out, args.only)
            print(f"\nRaw results: {args.out}. Problems: {problems}")
            return min(problems, 1)
        rows = store.read(args.results)
        if not rows:
            raise ValueError(f"no results in {args.results}")
        summary = report.summarize(rows)
        folder = Path(args.out)
        folder.mkdir(parents=True, exist_ok=True)
        (folder / "report.md").write_text(report.markdown(summary), encoding="utf-8")
        (folder / "report.html").write_text(report.html(summary), encoding="utf-8")
        print(f"Wrote {folder / 'report.md'} and {folder / 'report.html'}")
        return 0
    except (config.ConfigError, OSError, ValueError) as error:
        print(f"localbench: {error}")
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
