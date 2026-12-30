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
        """Append one line at once. Several threads call this at the same time."""
        line = json.dumps({"time": round(time.time(), 3), "process": os.getpid(), "kind": kind, **fields}, ensure_ascii=False)
        with self.lock, open(self.path, "a") as file:
            file.write(line + "\n")
            file.flush()
            os.fsync(file.fileno())

    def rows(self):
        """All complete lines. A line that was cut by a crash is left out."""
        rows = []
        for line in self.path.read_text().split("\n") if self.path.exists() else []:
            try:
                rows.append(json.loads(line))
            except ValueError:
                pass
        return rows

    def tokens(self):
        """Read + written, of all processes that worked on this run."""
        return sum(r["read"] + r["written"] for r in self.rows() if r["kind"] == "model")


class Model:
    """The only way to a model. It checks the budget before each call, and writes each call into the trace."""
    def __init__(self, chat, trace, tokens, seconds, request=None):
        self.chat, self.trace, self.limit, self.request = chat, trace, tokens, request or {}
        self.used = trace.tokens()  # after a crash: not zero
        self.end = time.monotonic() + seconds  # only this process: waiting for a person costs nothing
        self.lock = threading.Lock()

    def left(self):
        return max(0, self.limit - self.used)

    def as_agent(self, who):
        """A function like llm.chat for one agent. So run_agent() of Lesson 27 can use it."""
        def ask(messages, timeout=600, **options):
            for attempt in range(1, TRIES + 1):
                if not self.left():
                    raise BudgetUsed(f"{self.used} of {self.limit} tokens are used")
                seconds = self.end - time.monotonic()
                if seconds <= 0:
                    raise BudgetUsed("the time is over")
                began = time.monotonic()
                try:
                    reply = self.chat(messages, timeout=min(timeout, seconds), **self.request, **options)
                    break
                except LLMError as error:
                    self.trace.add("error", who=who, name=str(error)[:300])
                    if attempt == TRIES:
                        raise
                    time.sleep(PAUSE)
            read, written = reply.usage.get("prompt_tokens", 0), reply.usage.get("completion_tokens", 0)
            with self.lock:
                self.used += read + written
            self.trace.add("model", who=who, read=read, written=written, seconds=round(time.monotonic() - began, 2), finish=reply.finish,
                           server=getattr(reply, "server", ""), text=reply.text, calls=[[c["name"], c["arguments"]] for c in reply.tool_calls])
            return reply
        return ask
