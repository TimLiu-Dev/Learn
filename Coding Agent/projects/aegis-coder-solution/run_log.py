"""Milestone 6: a run that survives a crash.

Every answer of the model and every tool result is written to a SQLite file before the run goes on. After a crash,
the same loop starts again from the beginning. It takes the answers and results from the file until the file ends,
and then continues with the real model and the real tools.
"""

import json
import sqlite3
from collections.abc import Callable
from pathlib import Path

import base  # noqa: F401
from anthropic.types import Message
from microcoder.agent import run_tool
from microcoder.tools import ToolError, Workspace, same_endings


class RunLog:
    def __init__(self, file: Path):
        self.db = sqlite3.connect(file, isolation_level=None)  # every statement is saved at once
        self.db.execute("PRAGMA journal_mode=WAL")
        self.db.execute("PRAGMA synchronous=FULL")
        self.db.execute("CREATE TABLE IF NOT EXISTS events (key TEXT, kind TEXT, data TEXT, PRIMARY KEY (key, kind))")

    def add(self, key: str, kind: str, data: dict) -> None:
        self.db.execute("INSERT INTO events VALUES (?, ?, ?)", (key, kind, json.dumps(data)))

    def get(self, key: str, kind: str) -> dict | None:
        row = self.db.execute("SELECT data FROM events WHERE key = ? AND kind = ?", (key, kind)).fetchone()
        return json.loads(row[0]) if row else None


class Durable:
    """run_agent(ws, task, durable.call_model, execute=durable.execute)

    Make a new Durable for each start of the run, so that its counters begin at 0.
    """

    def __init__(self, log: RunLog, ask: Callable[[list], Message]):
        self.log, self.ask = log, ask
        self.replies = self.calls = 0  # how many of each this start has seen
        self.uncertain: list[str] = []

    def call_model(self, messages: list) -> Message:
        """The key is "model-1", "model-2", ... in the order of the calls.
        In the log (kind "reply"): return Message.model_validate(data), without a request.
        Not in the log: ask, add reply.to_dict(mode="json"), return the reply."""
        # >>> your part: Durable.call_model
        self.replies += 1
        key = f"model-{self.replies}"
        if saved := self.log.get(key, "reply"):
            return Message.model_validate(saved)
        reply = self.ask(messages)
        self.log.add(key, "reply", reply.to_dict(mode="json"))
        return reply
        # <<< end

    def execute(self, ws: Workspace, policy, name: str, arguments: dict, approve) -> tuple[str, bool]:
        """The key is "tool-1", "tool-2", ... There are three cases:

        1. "finished" is in the log: do not run the tool again. Put data["seen"] back into ws.seen, and return (data["text"], data["failed"]).
        2. Only "started" is in the log: the crash was during the tool, and nobody knows if it worked.
           Add the key to self.uncertain, and call self.repair(ws, name, arguments). If it returns a text, the action was done:
           use (text, False) as the result. If it returns None, run the tool.
        3. Nothing is in the log: add "started" with {"name", "arguments"} BEFORE the tool runs. Then run it with run_tool.
        In cases 2 and 3 add "finished" with {"text", "failed", "seen"}. seen is {path: ws.seen[path]} for the path
        in arguments, if ws.seen has it, else {}.
        """
        # >>> your part: Durable.execute
        self.calls += 1
        key = f"tool-{self.calls}"
        if saved := self.log.get(key, "finished"):
            ws.seen.update(saved["seen"])
            return saved["text"], saved["failed"]
        result = None
        if self.log.get(key, "started"):
            self.uncertain.append(key)
            text = self.repair(ws, name, arguments)
            result = (text, False) if text else None
        else:
            self.log.add(key, "started", {"name": name, "arguments": arguments})
        text, failed = result or run_tool(ws, policy, name, arguments, approve)
        path = arguments.get("path")
        self.log.add(key, "finished", {"text": text, "failed": failed, "seen": {path: ws.seen[path]} if path in ws.seen else {}})
        return text, failed
        # <<< end

    @staticmethod
    def repair(ws: Workspace, name: str, arguments: dict) -> str | None:
        """Was this change already done? Return a text if yes, None if the tool must run.

        create_file: done if the file exists with exactly this text.
        edit_file: ws.seen[path] is the text before the edit. Done if old is in it exactly once, and the file is now
        seen.replace(old, new). If old is not in it, replace changes nothing, and a failed edit would look finished.
        edit_file changed the line endings of old and new, so do the same: same_endings(seen, old).
        In both cases put the new text into ws.seen. All other tools only read or test: None, they can run again.
        A missing file, wrong or missing arguments, or a path outside the workspace: None. run_tool then gives the right error.
        ws.path(path) raises ToolError for a path outside, and reading can raise OSError or ValueError.
        """
        # >>> your part: Durable.repair
        path = arguments.get("path")
        if name not in ("create_file", "edit_file") or not isinstance(path, str):
            return None
        try:
            now = ws.path(path).read_bytes().decode("utf-8")
        except (ToolError, OSError, ValueError):
            return None
        if name == "create_file":
            expected = arguments.get("text")
        else:
            before, old, new = ws.seen.get(path), arguments.get("old"), arguments.get("new")
            if not (isinstance(before, str) and isinstance(old, str) and isinstance(new, str)) or not old:
                return None
            old, new = same_endings(before, old), same_endings(before, new)
            if before.count(old) != 1:
                return None
            expected = before.replace(old, new)
        if now != expected:
            return None
        ws.seen[path] = now
        return f"{'Created' if name == 'create_file' else 'Changed'} {path}. (Done before the restart.)"
        # <<< end
