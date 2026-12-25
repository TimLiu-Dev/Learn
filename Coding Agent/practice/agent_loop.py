"""Lesson 0008. A small research agent for the folder practice/notes:  python practice/agent_loop.py "What changed for tablets?" """

import sys
from pathlib import Path

from model import MODEL, client, text_of

NOTES = Path(__file__).parent / "notes"
MAX_STEPS, MAX_TOKENS = 8, 40_000


def list_notes() -> str:
    return "\n".join(sorted(p.name for p in NOTES.iterdir()))


def read_note(name: str) -> str:
    file = (NOTES / name).resolve()
    if not file.is_relative_to(NOTES.resolve()):
        raise PermissionError("Only files in the notes folder are allowed. Use list_notes.")
    return file.read_text()


TOOLS = {
    "list_notes": (list_notes, "List the names of all notes.", {}),
    "read_note": (read_note, "Read one note. Use a name from list_notes.", {"name": {"type": "string"}}),
}
SPECS = [{"name": name, "description": text, "input_schema": {"type": "object", "properties": fields, "required": list(fields)}} for name, (_, text, fields) in TOOLS.items()]


def run_agent(goal: str) -> str:
    """Repeat: ask the model, run its tools, send the results. Stop at an answer, MAX_STEPS or MAX_TOKENS.
    Print each tool call. Return the answer, or a sentence that says which limit was reached."""
    # TODO: run_agent
    raise NotImplementedError("run_agent")


if __name__ == "__main__":
    print(run_agent(" ".join(sys.argv[1:]) or "What changed for tablets?"))
