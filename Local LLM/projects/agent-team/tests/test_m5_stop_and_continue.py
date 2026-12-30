"""Milestone 5: a person decides, and kill -9 costs only the unfinished step."""
import os
import signal
import subprocess
import sys
import time
from pathlib import Path

import pytest
from agent_team.budget import Trace
from agent_team.files import Refused
from agent_team.team import Team

PROJECT = Path(__file__).resolve().parent.parent


def test_question(config, folder, fake):
    target = folder / "outside.md"
    target.write_text("old")
    result = Team(config).start("one", "?", target)
    assert result["status"] == "waiting" and target.read_text() == "old"
    assert result["question"]["path"] == str(target) and "ANSWER: 42" in result["question"]["text"], "show the real path and the real text"
    result = Team(config).answer("one", "yes")  # a new object, like a new process
    assert result["status"] == "done" and "ANSWER: 42" in target.read_text()
    assert fake.asked.count("writer") == 1


@pytest.mark.parametrize("text", ["no", "Yes please, but shorter"])
def test_not_yes(config, folder, fake, text):
    target = folder / "outside.md"
    Team(config).start("one", "?", target)
    result = Team(config).answer("one", text)
    assert not target.exists()
    if text == "no":
        assert result["status"] == "refused"
    else:
        assert result["status"] == "waiting" and "but shorter" in fake.prompts["writer"][1][-1]["content"]


def test_yes_is_only_for_the_path_you_saw(config, folder, monkeypatch):
    """After the question, a link appears at this path, or you answer from another folder."""
    Team(config).start("one", "?", folder / "outside.md")
    (folder / "outside.md").symlink_to(folder / "secret.txt")
    with pytest.raises(Refused):
        Team(config).answer("one", "yes")
    assert (folder / "secret.txt").read_text() == "top secret"
    monkeypatch.chdir(folder)
    Team(config).start("two", "?", "relative.md")
    monkeypatch.chdir(folder / "docs")
    Team(config).answer("two", "yes")
    assert (folder / "relative.md").exists() and not (folder / "docs" / "relative.md").exists()


def test_yes_is_not_for_a_file_that_came_later(config, folder):
    """The question said that nothing is replaced. Then a file appears at this path."""
    target = folder / "outside.md"
    assert Team(config).start("one", "?", target)["question"]["replaces an old file"] is False
    target.write_text("important")
    with pytest.raises(Refused):
        Team(config).answer("one", "yes")
    assert target.read_text() == "important"
    target.unlink()
    assert Team(config).answer("one", "yes")["status"] == "done", "the question must still wait"


def test_nobody_waits(config):
    team = Team(config)
    team.start("one", "?")
    for call in (lambda: team.answer("one", "yes"), lambda: team.resume("one"), lambda: team.start("one", "?"), lambda: team.start("../x", "?")):
        with pytest.raises(ValueError):
            call()


def command(folder, *arguments):
    return subprocess.Popen([sys.executable, "-m", "agent_team", "--config", folder / "team.toml", *arguments], cwd=PROJECT, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)


def kill_when(process, ready):
    """Send signal 9 at the moment when `ready` becomes true. The program cannot react to it."""
    end = time.monotonic() + 20
    while not ready():
        assert process.poll() is None, process.stdout.read()
        assert time.monotonic() < end, "the moment for the kill never came"
        time.sleep(0.02)
    time.sleep(0.2)
    process.send_signal(signal.SIGKILL)
    assert process.wait() == -signal.SIGKILL


def test_kill_the_writer(folder, fake):
    fake.hold.add("writer")
    kill_when(command(folder, "ask", "?", "--id", "k"), lambda: "writer" in fake.asked)
    before = list(fake.asked)
    fake.release()
    process = command(folder, "continue", "k")
    output = process.communicate(timeout=30)[0]
    assert process.returncode == 0, output
    assert fake.asked[len(before):] == ["writer", "checker"], "the plan and the search must not run again"
    assert (folder / "output" / "k.md").exists()
    rows = Trace(folder / "runs" / "k.jsonl").rows()
    assert len({r["process"] for r in rows}) == 2 and "lead" in {r.get("who") for r in rows}, "one trace, two processes"


def test_kill_one_worker(folder, fake):
    """The first worker is finished, the second one still works. After the kill, only the second one starts again."""
    normal = fake.says["worker"]
    fake.says["worker"] = lambda messages: (("b.md" in messages[1]["content"] and not fake.free.wait(20)) or True) and normal(messages)
    done = lambda: sum("Read a.md" in m[1]["content"] for m in fake.prompts["worker"]) == 2 and any("b.md" in m[1]["content"] for m in fake.prompts["worker"])
    kill_when(command(folder, "ask", "?", "--id", "k"), done)
    before = len(fake.prompts["worker"])
    fake.release()
    command(folder, "continue", "k").communicate(timeout=30)
    again = [m[1]["content"] for m in fake.prompts["worker"][before:]]
    assert again and not any("Read a.md" in text for text in again), "a finished worker must not work again"
    assert "Alpha" in fake.prompts["writer"][0][-1]["content"], "its facts must survive"


def test_kill_while_waiting(folder, fake):
    process = command(folder, "ask", "?", "--id", "w", "--to", str(folder / "outside.md"))
    assert "WAITING" in process.communicate(timeout=30)[0]
    command(folder, "answer", "w", "yes").communicate(timeout=30)
    assert "ANSWER: 42" in (folder / "outside.md").read_text()


def test_the_trace_has_no_hole(folder, fake):
    process = command(folder, "ask", "?", "--id", "t")
    process.communicate(timeout=30)
    rows = Trace(folder / "runs" / "t.jsonl").rows()
    assert sum(r["kind"] == "model" for r in rows) == len(fake.asked)
    assert [r["name"] for r in rows if r["kind"] == "node"] == ["plan", "search", "search", "write", "check", "approve", "save"]
    assert os.stat(folder / "runs" / "t.jsonl").st_size > 0
