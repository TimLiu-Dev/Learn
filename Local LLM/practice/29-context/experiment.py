"""One long task in a small window, in three ways.

    python3.11 practice/29-context/experiment.py            all three, with your context.py
    python3.11 practice/29-context/experiment.py --solution --mode notes

The agent reads 14 module files (about 900 tokens each) and must find something that no single file shows.
    all     nothing is removed
    trim    old results are removed when the window is 75% full
    notes   the same, and a tool saves facts outside the window
"""
import argparse
import random
import re
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE / "solution" if "--solution" in sys.argv else HERE), str(HERE.parent), str(HERE.parent / "27-agent-loop")]

from agent import SYSTEM, Limits, run_agent, tool
from context import ContextFull, Window
from llm import chat

NAMES = "login sync editor search photos export billing widgets backup sharing reminders themes import stats".split()
TASK = "Two modules use the same database version number. Which two modules, and which number? You must read every file in modules/. End with one line: ANSWER: module, module, number"


def make_project(folder):
    dice = random.Random(7)
    versions = dice.sample(range(20, 90), len(NAMES))
    versions[11] = versions[2]  # themes = editor
    words = "the module keeps its own state and sends events to the app when a user changes something in the screen".split()
    (folder / "modules").mkdir()
    for name, version in zip(NAMES, versions):
        filler = [" ".join(dice.choices(words, k=60)).capitalize() + "." for _ in range(13)]
        filler.insert(dice.randrange(3, 11), f"The database of this module has version {version}.")
        (folder / "modules" / f"{name}.md").write_text(f"# Module {name}\n\n" + "\n\n".join(filler))
    return {"editor", "themes", str(versions[2])}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--mode", choices=["all", "trim", "notes"], nargs="+", default=["all", "trim", "notes"])
    parser.add_argument("--limit", type=int, default=8000, help="size of the window in tokens")
    parser.add_argument("--seconds", type=float, default=300, help="time limit for one way")
    parser.add_argument("--solution", action="store_true")
    args = parser.parse_args()
    with tempfile.TemporaryDirectory() as temp:
        project = Path(temp)
        expected = make_project(project)
        for mode in args.mode:
            notes = []

            def save_note(text):
                notes.append(text)
                return "Saved. All notes so far:\n" + "\n".join(notes)

            tools = {"list_files": tool("list_files", "List all files.", lambda: "\n".join(sorted(f"modules/{p.name}" for p in (project / "modules").iterdir()))),
                     "read_file": tool("read_file", "Read one file.", lambda path: (project / "modules" / Path(path).name).read_text(), path="for example modules/login.md")}
            system = SYSTEM
            if mode == "notes":
                tools["save_note"] = tool("save_note", "Save facts that you need later. Old tool results disappear, notes do not.", save_note, text="Short facts")
                system += "\nOld tool results disappear from your context. Read one or two files, save the facts with save_note, then continue."
            window = Window(chat, limit=args.limit, start=9 if mode == "all" else 0.75)
            messages = [{"role": "system", "content": system}, {"role": "user", "content": TASK}]
            try:
                result = run_agent(messages, tools, window, Limits(turns=45, tokens=10**6, seconds=args.seconds))
            except ContextFull as error:
                print(f"{mode:<6} STOPPED: {error}")
                continue
            model = [s for s in result.steps if s["kind"] == "model"]
            last = result.answer.strip().splitlines()[-1].lower()  # only the last line counts: a long answer can name everything
            right = set(re.findall(r"[a-z]+|\d+", last.replace("answer", ""))) == expected
            print(f"{mode:<6} {'right' if right else 'WRONG'} ({result.status})  {len(model)} turns  largest prompt {max(s['read'] for s in model)}  "
                  f"read {sum(s['read'] for s in model)}  wrote {sum(s['written'] for s in model)}  cleanings {window.cleanings}  "
                  f"files read {sum(s.get('name') == 'read_file' for s in result.steps)}")
            print("       ", last[:200], flush=True)


if __name__ == "__main__":
    main()
