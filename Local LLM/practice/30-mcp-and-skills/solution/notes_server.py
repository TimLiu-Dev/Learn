"""An MCP server for a folder of Markdown notes.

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
def search_notes(words: str) -> str:
    """Find notes that contain all these words. Returns the names and first lines."""
    wanted = words.lower().split()
    found = []
    for file in sorted(FOLDER.glob("*.md")):
        text = file.read_text()
        if all(word in text.lower() for word in wanted):
            found.append(f"{file.stem}: {text.splitlines()[0].lstrip('# ')}")
    return "\n".join(found[:20]) or "No note contains all these words. Try fewer words."


@server.tool()
def read_note(name: str) -> str:
    """Read one complete note. `name` comes from search_notes, for example offline-first."""
    file = note_file(name)
    if not file.exists():
        raise ToolError(f"There is no note {name!r}. Use search_notes to find names.")
    return file.read_text()


@server.tool()
def add_note(name: str, text: str) -> str:
    """Save a new note in Markdown. It never replaces an existing note."""
    file = note_file(name)
    try:
        with open(file, "x") as new:  # "x": an error if the file exists
            new.write(text)
    except FileExistsError:
        raise ToolError(f"The note {name!r} exists already. Choose another name.") from None
    return f"Saved as {name}"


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
