"""One budget for all agents of a run, and a trace that survives a crash."""
import json
import os
import threading
import time
from pathlib import Path

from .llm import LLMError

TRIES, PAUSE = 3, 3.0  # a local server sometimes fails for one request. Asking again is safe: a chat request changes nothing


class BudgetUsed(Exception):
    """The tokens or the time of this run are used."""


class Trace:
    """One JSON object on each line. The lines of a killed process stay, so they also say what the run has cost until now."""
    def __init__(self, path):
        self.path, self.lock = Path(path), threading.Lock()
        self.path.parent.mkdir(parents=True, exist_ok=True)
        if self.path.exists() and self.path.read_bytes()[-1:] not in (b"", b"\n"):  # a crash cut the last line: do not write behind it
            with open(self.path, "a") as file:
                file.write("\n")

    def add(self, kind, **fields):
        """Append one line at once: process (os.getpid()), kind and all fields. Several threads call this at the same time."""
        raise NotImplementedError("add")

    def rows(self):
        """All complete lines. A line that was cut by a crash is left out."""
        raise NotImplementedError("rows")

    def tokens(self):
        """Read + written, of all processes that worked on this run."""
        raise NotImplementedError("tokens")


class Model:
    """The only way to a model. It checks the budget before each call, and writes each call into the trace."""
    def __init__(self, chat, trace, tokens, seconds, request=None):
        self.chat, self.trace, self.limit, self.request = chat, trace, tokens, request or {}
        self.used = trace.tokens()  # after a crash: not zero
        self.end = time.monotonic() + seconds  # only this process: waiting for a person costs nothing
        self.lock = threading.Lock()

    def left(self):
        """Tokens that may still be used, never less than 0."""
        raise NotImplementedError("left")

    def as_agent(self, who):
        """A function like llm.chat for one agent. So run_agent() of Lesson 27 can use it.

        Before the call: raise BudgetUsed if no tokens or no time are left. Do not ask the model then.
        The call: self.chat(messages, timeout=..., **self.request, **options). It may not take longer than the rest of the time.
        LLMError: write a line of kind "error" (who, name), wait PAUSE seconds and ask again, at most TRIES times. Then raise it.
        Look at the budget before each try: a server that hangs can use all the time.
        After the call: add read + written to self.used (several threads do this), and one line to the trace:
        kind "model" with who, read, written, seconds, finish, server, text and calls ([[name, arguments], ...])."""
        raise NotImplementedError("as_agent")
