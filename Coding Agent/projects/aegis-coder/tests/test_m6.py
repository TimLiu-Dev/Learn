import json
import shutil

import aegis
import pytest
from conftest import reply, tool
from microcoder import agent, tools
from microcoder.agent import run_agent
from microcoder.policy import Policy
from microcoder.tools import Workspace

from run_log import Durable, RunLog

SCRIPT = [
    reply(tool("read_file", id="a", path="calc.py")),
    reply(tool("edit_file", id="b", path="calc.py", old="a - b", new="a + b")),
    reply(tool("create_file", id="c", path="notes.txt", text="repaired\n")),
    reply("Repaired."),
]


class Crash(BaseException):
    pass


class Model:
    """Gives the answers of SCRIPT. It counts the requests and can crash instead of answer number crash_at."""

    def __init__(self, crash_at=None):
        self.requests, self.crash_at = 0, crash_at

    def __call__(self, messages):
        number = sum(m["role"] == "assistant" for m in messages)
        if number == self.crash_at:
            raise Crash
        self.requests += 1
        return SCRIPT[number]


def start(ws, file, model):
    """A new process has a new Workspace, a new Durable, and only the files on the disk."""
    durable = Durable(RunLog(file), model)
    return run_agent(Workspace(ws.root), "Repair add().", durable.call_model, execute=durable.execute), durable


@pytest.mark.parametrize("crash_at", [1, 2, 3])
def test_continues_after_a_crash_between_steps(ws, tmp_path, crash_at):
    with pytest.raises(Crash):
        start(ws, tmp_path / "log", Model(crash_at))
    model = Model()
    result, durable = start(ws, tmp_path / "log", model)
    assert result.status == "done" and model.requests == 4 - crash_at and durable.uncertain == []
    assert (ws.root / "calc.py").read_text().count("a + b") == 1


@pytest.mark.parametrize("when", ["before", "after"])
@pytest.mark.parametrize("name", ["edit_file", "create_file"])
def test_crash_during_a_change(ws, tmp_path, monkeypatch, name, when):
    real = getattr(tools, name)

    def crash(*args, **kwargs):
        if when == "after":
            real(*args, **kwargs)
        raise Crash

    monkeypatch.setattr(tools, name, crash)
    with pytest.raises(Crash):
        start(ws, tmp_path / "log", Model())
    monkeypatch.setattr(tools, name, real)
    result, durable = start(ws, tmp_path / "log", Model())
    assert result.status == "done" and len(durable.uncertain) == 1
    assert start(ws, tmp_path / "log", Model())[1].uncertain == []  # "finished" was written in the second start
    assert not any(b["is_error"] for m in result.messages if isinstance(m["content"], list) and m["role"] == "user" for b in m["content"])
    assert (ws.root / "calc.py").read_text() == "def add(a, b):\n    return a + b\n" and (ws.root / "notes.txt").read_text() == "repaired\n"


def test_finished_tools_do_not_run_again(ws, tmp_path, monkeypatch):
    start(ws, tmp_path / "log", Model())
    monkeypatch.setattr(tools, "edit_file", lambda *a, **k: 1 / 0)
    model = Model()
    assert start(ws, tmp_path / "log", model)[0].status == "done" and model.requests == 0


def test_started_is_written_before_the_tool_runs(ws, tmp_path, monkeypatch):
    log, seen = RunLog(tmp_path / "log"), []
    monkeypatch.setattr(tools, "read_file", lambda *a, **k: seen.append(log.get("tool-1", "started")) or "text")
    Durable(log, None).execute(ws, Policy(), "read_file", {"path": "calc.py"}, None)
    assert seen == [{"name": "read_file", "arguments": {"path": "calc.py"}}]


def test_errors_are_remembered_too(ws, tmp_path):
    first = Durable(RunLog(tmp_path / "log"), None).execute(ws, Policy(), "read_file", {"path": "nothing.py"}, None)
    (ws.root / "nothing.py").write_text("now it exists")
    assert Durable(RunLog(tmp_path / "log"), None).execute(ws, Policy(), "read_file", {"path": "nothing.py"}, None) == first and first[1] is True


def test_repair_ignores_other_tools_and_bad_paths(ws):
    assert Durable.repair(ws, "run_tests", {}) is None
    (ws.root.parent / "outside.txt").write_text("x")
    assert Durable.repair(ws, "create_file", {"path": "../outside.txt", "text": "x"}) is None
    assert Durable.repair(ws, "create_file", {"path": "calc.py", "text": 1}) is None
    assert Durable.repair(ws, "edit_file", {"path": "calc.py"}) is None
    assert agent.run_tool is not None


def test_repair_recognises_only_a_real_change(ws):
    ws.seen["calc.py"] = (ws.root / "calc.py").read_text()
    assert Durable.repair(ws, "edit_file", {"path": "calc.py", "old": "not there", "new": "x"}) is None
    assert Durable.repair(ws, "edit_file", {"path": "calc.py", "old": "a - b", "new": "a + b"}) is None  # not done yet
    (ws.root / "calc.py").write_text("def add(a, b):\n    return a + b\n")
    assert Durable.repair(ws, "edit_file", {"path": "calc.py", "old": "a - b", "new": "a + b"})
    assert "a + b" in ws.seen["calc.py"]


def test_repair_knows_windows_line_endings(ws):
    ws.seen["win.txt"] = "one\r\ntwo\r\n"
    (ws.root / "win.txt").write_bytes(b"1\r\n2\r\n")
    assert Durable.repair(ws, "edit_file", {"path": "win.txt", "old": "one\ntwo", "new": "1\n2"})


def test_a_summary_is_not_written_twice(ws, tmp_path, monkeypatch):
    summaries = []
    monkeypatch.setattr(aegis, "summarize", lambda text: summaries.append(text) or "The next step is the edit.")
    folder = tmp_path / "run"
    shutil.copytree(ws.root, folder / "project")
    (folder / "run.json").write_text(json.dumps({"task": "Repair add().", "compact": 50, "yes": True, "log": True}))

    def model(crash_at):
        number = iter(range(1 if crash_at else 2, 9))

        def ask(messages):
            n = next(number)
            if n == crash_at:
                raise Crash
            return SCRIPT[n - 1]

        return ask

    with pytest.raises(Crash):
        aegis.start(folder, model(2))  # after the first answer and the first summary
    assert len(summaries) == 1
    aegis.start(folder, model(None))
    assert len(summaries) == 3  # two new ones, for the answers 3 and 4
