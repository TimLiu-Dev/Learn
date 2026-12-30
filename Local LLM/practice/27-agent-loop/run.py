"""Run the agent on the small project in this folder, with your own model.

    python3.11 practice/27-agent-loop/run.py
    python3.11 practice/27-agent-loop/run.py "Your own question about the project" --turns 3
"""
import argparse
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))

from agent import Limits, print_steps, run_agent, tool
from llm import chat

PROJECT = HERE / "project"


def list_files():
    return "\n".join(sorted(str(p.relative_to(PROJECT)) for p in PROJECT.rglob("*") if p.is_file()))


def read_file(path):
    file = (PROJECT / path).resolve()
    if not file.is_relative_to(PROJECT):
        raise ValueError("the path is outside the project")
    return file.read_text()


TOOLS = {
    "list_files": tool("list_files", "List all files of the project.", list_files),
    "read_file": tool("read_file", "Read one text file of the project.", read_file, path="Path as list_files shows it"),
}

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("task", nargs="?", default="Compare the README with the code. Which number is different? Name the file and both values.")
    parser.add_argument("--turns", type=int, default=12)
    args = parser.parse_args()
    print_steps(run_agent(args.task, TOOLS, chat, Limits(turns=args.turns)))
