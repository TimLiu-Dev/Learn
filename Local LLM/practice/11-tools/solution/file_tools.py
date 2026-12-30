"""Two tools for reading a folder. The model can never leave the folder."""
from pathlib import Path

from toolkit import Tool


def safe_path(root, path):
    """Return the complete path inside root. Raise ValueError if the path leads outside."""
    root = Path(root).resolve()
    full = (root / path).resolve()  # resolve first, then compare
    if not full.is_relative_to(root):
        raise ValueError(f"{path} is outside the folder")
    return full


def file_tools(root):
    """The tools list_files and read_file for one folder."""
    root = Path(root).resolve()

    def list_files():
        return "\n".join(sorted(str(p.relative_to(root)) for p in root.rglob("*") if p.is_file()))

    def read_file(path, start=1, lines=100):
        text = safe_path(root, path).read_text().splitlines()
        first = max(start, 1)
        part = text[first - 1 : first - 1 + lines]
        result = [f"{number}: {line}" for number, line in enumerate(part, first)]
        rest = len(text) - (first - 1 + len(part))
        if rest > 0:
            result.append(f"[{rest} more lines. Continue with start={first + len(part)}]")
        return "\n".join(result)

    return [
        Tool("list_files", "List all files in the notes folder.", {"type": "object", "properties": {}, "required": []}, list_files),
        Tool(
            "read_file",
            "Read a text file from the notes folder. Lines are numbered, starting with 1.",
            {
                "type": "object",
                "properties": {
                    "path": {"type": "string", "description": "Path as shown by list_files, for example team.md"},
                    "start": {"type": "integer", "description": "First line, default 1"},
                    "lines": {"type": "integer", "description": "How many lines, default 100"},
                },
                "required": ["path"],
            },
            read_file,
        ),
    ]
