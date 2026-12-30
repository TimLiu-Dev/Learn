"""The only door to the disk. Every path of a model goes through this class."""
import hashlib
import os
from pathlib import Path

from .loop import tool

MAX_LINES = 40  # for one search


class Refused(Exception):
    """This path is not allowed."""


def digest(path, text):
    """A name for exactly this text in exactly this place. A person approves this, not only a file name.

    `path` must be the real path that the person saw. It is not resolved here: a link that appears later leads to another place."""
    return hashlib.sha256(f"{path}\n{text}".encode()).hexdigest()


class Files:
    def __init__(self, docs, output):
        self.docs, self.output = Path(docs).resolve(), Path(output).resolve()

    def names(self):
        """Sorted names of all files below docs, with / between folders. No hidden files or folders, and no links that lead outside."""
        found = []
        for path in self.docs.rglob("*"):
            name = path.relative_to(self.docs)
            if path.is_file() and not any(part.startswith(".") for part in name.parts) and path.resolve().is_relative_to(self.docs):
                found.append(name.as_posix())
        return sorted(found)

    def read(self, name):
        """The text of one file of names(). Everything else raises Refused, with a message that helps the model."""
        if name not in self.names():
            raise Refused(f"{name!r} is not a file in the documents. Use list_files to see the names.")
        return (self.docs / name).read_text(errors="replace")

    def search(self, words):
        """Lines that contain at least one of the words, as "file:line: text". Lines with more of the words come first."""
        wanted = [w for w in words.lower().replace(",", " ").split() if len(w) > 2]
        hits = []
        for name in self.names():
            for number, line in enumerate(self.read(name).splitlines(), 1):
                count = sum(w in f"{name} {line}".lower() for w in wanted)
                if count and line.strip():
                    hits.append((-count, name, number, line.strip()[:300]))
        hits.sort()
        lines = [f"{name}:{number}: {line}" for _, name, number, line in hits[:MAX_LINES]]
        if len(hits) > MAX_LINES:
            lines.append(f"[{len(hits)} lines found, only {MAX_LINES} shown. Use other words, or read a file.]")
        return "\n".join(lines) or "Nothing found. Try other words."

    def is_free(self, path):
        """True if a report may be written there without a question: a new or old file inside the output folder."""
        path = Path(path).resolve()
        return path != self.output and path.is_relative_to(self.output)

    def save(self, path, text, approved=""):
        """Write the report. Outside the output folder, `approved` must be digest(path, text). Doing it twice changes nothing."""
        path = Path(path).resolve()
        if not self.is_free(path) and approved != digest(path, text):
            raise Refused(f"Nobody approved this text for {path}")
        path.parent.mkdir(parents=True, exist_ok=True)
        draft = path.with_name(f".{path.name}.{os.getpid()}")
        draft.write_text(text)
        os.replace(draft, path)  # the complete file or the old one, never half of it
        return str(path)

    def tools(self):
        """What an agent gets. There is no tool that writes."""
        return {
            "list_files": tool("list_files", "Names of all documents.", lambda: "\n".join(self.names())),
            "search_text": tool("search_text", "Find lines in all documents.", self.search, words="One or more words, for example: login timeout"),
            "read_file": tool("read_file", "Read one document.", self.read, name="Name from list_files or search_text"),
        }
