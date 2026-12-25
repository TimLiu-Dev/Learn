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
    # >>> your part: run_agent
    messages, used = [{"role": "user", "content": goal}], 0
    for _ in range(MAX_STEPS):
        reply = client.messages.create(model=MODEL, max_tokens=4000, system="Answer only from the notes. Name the note.", tools=SPECS, messages=messages)
        used += reply.usage.input_tokens + reply.usage.output_tokens
        if reply.stop_reason != "tool_use":
            return text_of(reply) or f"No answer ({reply.stop_reason})."
        if used > MAX_TOKENS:
            return f"Stopped: the run used {used} tokens."
        results = []
        for block in reply.content:
            if block.type != "tool_use":
                continue
            print(f"  {block.name} {dict(block.input)}")
            try:
                content, failed = TOOLS[block.name][0](**block.input), False
            except Exception as error:
                content, failed = f"{type(error).__name__}: {error}", True
            results.append({"type": "tool_result", "tool_use_id": block.id, "content": content, "is_error": failed})
        messages += [{"role": "assistant", "content": reply.content}, {"role": "user", "content": results}]
    return f"Stopped after {MAX_STEPS} steps."
    # <<< end


if __name__ == "__main__":
    print(run_agent(" ".join(sys.argv[1:]) or "What changed for tablets?"))
