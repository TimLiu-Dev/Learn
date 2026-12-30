"""Raw results: one JSON object per line. A stopped run continues, because every job has a key."""
import hashlib
import json
from pathlib import Path


def key_of(*parts):
    """16 characters that depend only on the content of `parts`, not on the order inside dictionaries.

    The same parts give the same key tomorrow, so do not use Python's own hash().
    """
    raise NotImplementedError("key_of")


def append(path, row):
    """Add one row as one line of JSON. Create the folder if it is missing.

    If the last line of the file was cut by a crash (no line break at the end), start a new line first.
    """
    raise NotImplementedError("append")


def read(path):
    """All complete rows as a list. Leave out lines that are no valid JSON. A missing file gives an empty list.
    """
    raise NotImplementedError("read")


def finished(rows):
    """The set of keys of all rows that have a key and no "error".

    A failed job is not finished, so the next start tries it again.
    """
    raise NotImplementedError("finished")
