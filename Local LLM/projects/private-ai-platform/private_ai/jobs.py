"""The board between the web process and the worker: one table in SQLite. It decides nothing about models.

    queued -> running -> done | failed | refused
      ^          |
      |          +-> waiting for a person
      +-- answer ----------+
"""
import json
import secrets
import sqlite3
import time
from contextlib import closing, contextmanager

OPEN = "('queued', 'running', 'waiting')"


class Problem(Exception):
    """The request does not fit the board. `status` is the HTTP status for the client."""

    def __init__(self, status, message):
        super().__init__(message)
        self.status = status


class Jobs:
    def __init__(self, path, most_open=3):
        self.path, self.most_open = path, most_open
        with self.change() as db:
            db.execute("""CREATE TABLE IF NOT EXISTS jobs (
                id TEXT PRIMARY KEY, user TEXT, key TEXT, question TEXT, publish INTEGER, status TEXT,
                asked TEXT,          -- digest of the text that waits for a decision
                answer TEXT, answer_to TEXT,  -- what the person said, and to which digest
                result TEXT, tries INTEGER DEFAULT 0, not_before REAL DEFAULT 0, created REAL, changed REAL,
                UNIQUE (user, key))""")

    @contextmanager
    def change(self):
        """One transaction that nobody can interrupt, also no other process."""
        with closing(sqlite3.connect(self.path, timeout=10, isolation_level=None)) as db:
            db.row_factory = sqlite3.Row
            db.execute("BEGIN IMMEDIATE")
            try:
                yield db
                db.execute("COMMIT")
            except BaseException:
                db.execute("ROLLBACK")
                raise

    # ----- For the web process: every method needs the user -----

    def create(self, user, key, question, publish):
        """(job, is it new?). The same user and the same key always mean the same job, also after a lost answer or a double click.

        The same key with another question or another `publish`: Problem 422. Too many open jobs: Problem 429, but only for a new one.
        Everything happens inside one `with self.change() as db`, so two requests at the same moment cannot both win."""
        raise NotImplementedError("create")  # milestone 3

    def get(self, user, job_id):
        """A job of another user does not exist for you: the same 404 as for an invented id."""
        raise NotImplementedError("get")  # milestone 3

    def list(self, user):
        with self.change() as db:
            return [dict(r) for r in db.execute("SELECT * FROM jobs WHERE user = ? ORDER BY created DESC LIMIT 20", (user,))]

    def answer(self, user, job_id, text, digest):
        """The decision of the person. It counts only for the text with this digest, and only once.

        A foreign or unknown job: 404, as in get(). Not waiting, or waiting with another text: Problem 409. Then the job is `queued` again."""
        raise NotImplementedError("answer")  # milestone 3

    # ----- For the worker -----

    def recover(self):
        """After a crash: a job that still says `running` has no worker. Only the one worker may call this, at its start."""
        raise NotImplementedError("recover")  # milestone 3

    def claim(self):
        """Take the oldest queued job whose `not_before` is over: set it to `running` and return it, in one step. Or None."""
        raise NotImplementedError("claim")  # milestone 3

    def finish(self, job, status, result, asked=None):
        """Save the end of a step: done, failed, refused, or waiting with the digest of the question."""
        with self.change() as db:
            db.execute("UPDATE jobs SET status = ?, result = ?, asked = ?, answer = NULL, answer_to = NULL, tries = 0, changed = ? WHERE id = ?",
                       (status, json.dumps(result, ensure_ascii=False), asked, time.time(), job["id"]))

    def later(self, job, most=5):
        """The model did not answer. Try again after 30, 60, 120, 240 seconds. Returns False if it was the last try."""
        if job["tries"] + 1 >= most:
            return False
        with self.change() as db:
            db.execute("UPDATE jobs SET status = 'queued', tries = tries + 1, not_before = ?, changed = ? WHERE id = ?",
                       (time.time() + 30 * 2 ** job["tries"], time.time(), job["id"]))
        return True

    # ----- For the metrics -----

    def count(self, status):
        with self.change() as db:
            return db.execute("SELECT count(*) FROM jobs WHERE status = ?", (status,)).fetchone()[0]

    def longest_silence(self):
        """Seconds since the worker did something: the last change of the running job, or of the oldest queued job if none runs.

        High: no worker, or a stuck one. A long line behind a working worker is not silence."""
        raise NotImplementedError("longest_silence")  # milestone 5
