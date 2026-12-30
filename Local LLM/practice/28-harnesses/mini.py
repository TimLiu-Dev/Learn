"""Your loop from Lesson 27 as a small coding harness. compare.py starts it inside a sandbox.

Do not run it directly in a folder that matters: it can start every shell command.
"""
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE.parent), str(HERE.parent / "27-agent-loop")]

from agent import Limits, print_steps, run_agent, tool
from llm import chat


def shell(command):
    done = subprocess.run(command, shell=True, capture_output=True, text=True, timeout=60)
    return f"exit code {done.returncode}\n{done.stdout}{done.stderr}"


def write_file(path, content):
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    Path(path).write_text(content)
    return f"{len(content)} characters written to {path}"


TOOLS = {
    "shell": tool("shell", "Run one shell command in the project folder. Use it to list, read and search files and to run programs.", shell, command="The command"),
    "write_file": tool("write_file", "Create or replace one text file.", write_file, path="Path of the file", content="The complete new content"),
}

if __name__ == "__main__":
    print_steps(run_agent(sys.argv[1], TOOLS, chat, Limits(turns=25, tokens=400_000, reply_tokens=8000)))
