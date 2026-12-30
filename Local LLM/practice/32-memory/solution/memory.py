"""A memory for an agent in one SQLite file. The rules are in the code, not in a prompt.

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
        """Return "saved", "waiting" (a person must confirm) or "ignored" (a stronger source says something else)."""
        day = day or date.today().isoformat()
        until = (date.fromisoformat(day) + timedelta(days=keep_days)).isoformat() if keep_days else None
        # Text from documents and web pages can contain planted instructions. It never becomes active by itself.
        state = "waiting" if source == "document" else "active"
        with self.db:
            if state == "active":
                now = self._active(key, day)
                if now and STRENGTH[now.source] > STRENGTH[source] and now.value != value:
                    return "ignored"
                self.db.execute("UPDATE facts SET state = 'old' WHERE key = ? AND state = 'active'", (key,))
            self.db.execute("INSERT INTO facts VALUES (?, ?, ?, ?, ?, ?)", (key, value, source, day, until, state))
        return "saved" if state == "active" else "waiting"

    def waiting(self):
        return [Fact(*row) for row in self.db.execute("SELECT key, value, source, day FROM facts WHERE state = 'waiting' ORDER BY rowid")]

    def confirm(self, key, day=None):
        """A person accepts a waiting fact. It counts as said by the person."""
        fact = next(f for f in self.waiting() if f.key == key)
        with self.db:
            self.db.execute("DELETE FROM facts WHERE key = ? AND state = 'waiting'", (key,))
        return self.remember(key, fact.value, "person", day)

    def recall(self, question, today=None, limit=5):
        """The active facts that share the most words with the question. Best first, never expired ones."""
        asked = words(question)
        found = [(len(asked & words(f"{f.key} {f.value}")), f.day, f) for f in self.all(today)]
        found = [entry for entry in found if entry[0] > 0]
        return [fact for _, _, fact in sorted(found, key=lambda entry: entry[:2], reverse=True)[:limit]]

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
