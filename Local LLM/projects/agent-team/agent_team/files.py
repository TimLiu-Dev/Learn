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
        raise NotImplementedError("names")

    def read(self, name):
        """The text of one file of names(). Everything else raises Refused, with a message that helps the model."""
        raise NotImplementedError("read")

    def search(self, words):
        """Lines that contain at least one of the words, as "file:line: text". Lines with more of the words come first."""
        raise NotImplementedError("search")

    def is_free(self, path):
        """True if a report may be written there without a question: a new or old file inside the output folder."""
        raise NotImplementedError("is_free")

    def save(self, path, text, approved=""):
        """Write the report. Outside the output folder, `approved` must be digest(path, text). Doing it twice changes nothing."""
        raise NotImplementedError("save")

    def tools(self):
        """What an agent gets. There is no tool that writes."""
        return {
            "list_files": tool("list_files", "Names of all documents.", lambda: "\n".join(self.names())),
            "search_text": tool("search_text", "Find lines in all documents.", self.search, words="One or more words, for example: login timeout"),
            "read_file": tool("read_file", "Read one document.", self.read, name="Name from list_files or search_text"),
        }
