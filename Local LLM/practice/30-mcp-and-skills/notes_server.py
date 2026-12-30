"""An MCP server for a folder of Markdown notes. Two tools are missing: search_notes and add_note.

    python notes_server.py FOLDER                 over stdin and stdout: the harness starts it
    python notes_server.py FOLDER --http 8100     over HTTP on this machine only
"""
import argparse
import re
from pathlib import Path

from mcp.server import MCPServer
from mcp.server.mcpserver.exceptions import ToolError

parser = argparse.ArgumentParser()
parser.add_argument("folder", type=Path)
parser.add_argument("--http", type=int, metavar="PORT")
args = parser.parse_args()
FOLDER = args.folder.resolve(strict=True)

server = MCPServer("notes", instructions="Decision notes of the notes-app team. Search first, then read.")


def note_file(name: str) -> Path:
    # Only simple names. This rule also stops "../secret" and "/etc/passwd".
    # The model reads the text of a ToolError. Any other exception arrives as "Error executing tool" without a reason.
    if not re.fullmatch(r"[a-z0-9-]{1,60}", name):
        raise ToolError(f"{name!r} is not a note name. Use small letters, digits and hyphens, for example offline-first")
    return FOLDER / f"{name}.md"


@server.tool()
def read_note(name: str) -> str:
    """Read one complete note. `name` comes from search_notes, for example offline-first."""
    file = note_file(name)
    if not file.exists():
        raise ToolError(f"There is no note {name!r}. Use search_notes to find names.")
    return file.read_text()


# TODO 1: search_notes(words: str) -> str
#   Find notes that contain all the words (small and capital letters are equal).
#   One line for each note: "offline-first: Decision: save offline first"
#   Nothing found? Say so in a sentence that helps the model to go on.

# TODO 2: add_note(name: str, text: str) -> str
#   Save a new note. An existing note must not be replaced: open the file with mode "x",
#   and turn FileExistsError into a ToolError that says "exists already".
#   Use note_file(), so that a bad name is refused.


@server.resource("notes://index")
def index() -> str:
    """The names of all notes."""
    return "\n".join(sorted(file.stem for file in FOLDER.glob("*.md")))


@server.prompt()
def review(name: str) -> str:
    """Ask for a critical review of one decision."""
    return f"Read the note {name}. Name the weakest point of the decision and one question that the team must answer."


if __name__ == "__main__":
    if args.http:
        server.run("streamable-http", host="127.0.0.1", port=args.http)
    else:
        server.run()  # stdio: never print() here, the output belongs to the protocol
