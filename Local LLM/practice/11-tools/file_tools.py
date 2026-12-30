"""Two tools for reading a folder. The model can never leave the folder."""
from pathlib import Path

from toolkit import Tool


def safe_path(root, path):
    """Return the complete path inside root. Raise ValueError if the path leads outside."""
    # TODO: Path.resolve() removes ".." and follows links. Path.is_relative_to(other) compares two paths.
    raise NotImplementedError("safe_path")


def file_tools(root):
    """The tools list_files and read_file for one folder."""
    root = Path(root).resolve()

    def list_files():
        # TODO: the relative path of every file, sorted, one in each line. Use root.rglob("*").
        raise NotImplementedError("list_files")

    def read_file(path, start=1, lines=100):
        # TODO: use safe_path. Return the lines from `start`, each with its number: "3: text".
        # If there are more lines, the last line says so: "[12 more lines. Continue with start=101]"
        raise NotImplementedError("read_file")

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
