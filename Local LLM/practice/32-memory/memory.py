"""A memory for an agent in one SQLite file. The rules are in the code, not in a prompt.

Write `remember` and `recall`, then run:   python3.11 practice/32-memory/test_memory.py

    memory = Memory("memory.db")
    memory.remember("test command", "./gradlew testDebugUnitTest", source="person")
    memory.recall("How do I run the test?")     # [Fact(...)]
    memory.forget("test command")

Sources, from strong to weak:  person > tool > document
"""
import re
import sqlite3
from dataclasses import dataclass
from datetime import date, timedelta

STRENGTH = {"person": 3, "tool": 2, "document": 1}


@dataclass
class Fact:
    key: str
    value: str
    source: str
    day: str

    def line(self):
        return f"- {self.key}: {self.value} (from {self.source}, {self.day})"


def words(text):
    return {w for w in re.findall(r"[a-z0-9]+", text.lower()) if len(w) > 2}


class Memory:
    def __init__(self, path=":memory:"):
        self.db = sqlite3.connect(path)
        self.db.execute("PRAGMA secure_delete = ON")  # forget() also overwrites the bytes in the file
        self.db.execute("""CREATE TABLE IF NOT EXISTS facts (
            key TEXT, value TEXT, source TEXT, day TEXT, until TEXT, state TEXT)""")  # state: active, old, waiting

    def remember(self, key, value, source, day=None, keep_days=None):
        """Return "saved", "waiting" (a person must confirm) or "ignored" (a stronger source says something else).

        1. source "document": save with the state "waiting". It never becomes active by itself.
        2. An active fact with the same key, a stronger source and another value: change nothing, return "ignored".
        3. Otherwise the active fact with this key becomes "old", and the new one is "active".
        `until` is day + keep_days, or None.
        """
        raise NotImplementedError("remember")

    def waiting(self):
        return [Fact(*row) for row in self.db.execute("SELECT key, value, source, day FROM facts WHERE state = 'waiting' ORDER BY rowid")]

    def confirm(self, key, day=None):
        """A person accepts a waiting fact. It counts as said by the person."""
        fact = next(f for f in self.waiting() if f.key == key)
        with self.db:
            self.db.execute("DELETE FROM facts WHERE key = ? AND state = 'waiting'", (key,))
        return self.remember(key, fact.value, "person", day)

    def recall(self, question, today=None, limit=5):
        """The active facts that share the most words with the question. Best first, never expired ones.

        Two facts with the same number of common words: the newer one first. No common word: do not return it.
        """
        raise NotImplementedError("recall")

    def forget(self, key):
        """Delete a fact with its history. Return the number of deleted rows."""
        with self.db:
            return self.db.execute("DELETE FROM facts WHERE key = ?", (key,)).rowcount

    def all(self, today=None):
        today = today or date.today().isoformat()
        return [Fact(*row) for row in self.db.execute(
            "SELECT key, value, source, day FROM facts WHERE state = 'active' AND (until IS NULL OR until >= ?) ORDER BY rowid", (today,))]

    def _active(self, key, today):
        return next((f for f in self.all(today) if f.key == key), None)
