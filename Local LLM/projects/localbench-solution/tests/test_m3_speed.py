"""Milestone 3: long prompts, several requests, and a run that continues."""
from fake_server import FakeServer
from helpers import config, target

from localbench import runner, speed, store


def test_prompts():
    short, long = speed.make_prompt(100), speed.make_prompt(3000)
    assert short.splitlines()[0] != speed.make_prompt(100).splitlines()[0], "every prompt needs a new first line, or the cache answers"
    assert len(long) > 10 * len(short)


def test_single():
    with FakeServer(wait=0.1, gap=0.01) as server:
        row = speed.single(target(server.base), 1000, 20)
    assert set(row) == {"read", "cached", "written", "ttft", "write_speed", "read_speed"}
    assert abs(row["read_speed"] - row["read"] / row["ttft"]) < 10, "reading speed = prompt tokens / time to the first token"


def test_together():
    with FakeServer(wait=0.2, pieces=9) as server:
        row = speed.together(target(server.base), 4, 100, 20)
    assert row["written"] == 40
    assert 0.2 <= row["seconds"] < 0.5, "the four requests must run at the same time, not one after the other"
    assert abs(row["total_speed"] - row["written"] / row["seconds"]) < 1


def test_run_and_continue(tmp_path):
    out = tmp_path / "r.jsonl"
    with FakeServer(trouble=[None, "500"]) as server:  # the first request is the warm-up
        plan = config(tmp_path, target(server.base))
        assert runner.run(plan, out, say=lambda text: None) == 1
        first = len(server.requests)
        assert runner.run(plan, out, say=lambda text: None) == 0
        assert len(server.requests) == first + 2, "the second start only repeats the failed job, after one warm-up"
        assert runner.run(plan, out, say=lambda text: None) == 0
        assert len(server.requests) == first + 2, "everything is done: no request, not even a warm-up"
    rows = store.read(out)
    assert sum(row["kind"] == "session" for row in rows) == 2
    assert len(store.finished(rows)) == 6  # 2 repeats x (1 prompt length + 2 parallel levels)


def test_a_new_setting_is_a_new_experiment(tmp_path):
    out = tmp_path / "r.jsonl"
    with FakeServer() as server:
        runner.run(config(tmp_path, target(server.base, settings="MTP on")), out, say=lambda text: None)
        runner.run(config(tmp_path, target(server.base, settings="MTP off")), out, say=lambda text: None)
    assert len(store.finished(store.read(out))) == 12


def test_facts_and_missing_server(tmp_path):
    out = tmp_path / "r.jsonl"
    with FakeServer(status={"version": "0.8.7", "model_memory_used": 65156598793}) as server:
        gone = target("http://127.0.0.1:9/v1", name="z13")
        assert runner.run(config(tmp_path, gone, target(server.base)), out, say=lambda text: None) == 1, "a missing machine must not stop the other one"
    session = store.read(out)[0]
    assert (session["target"], session["version"], session["memory_gb"]) == ("mac", "0.8.7", 65.2)


def test_gives_up_on_a_broken_server(tmp_path):
    with FakeServer(trouble=[None] + ["500"] * 50) as server:
        assert runner.run(config(tmp_path, target(server.base), repeats=10), tmp_path / "r.jsonl", say=lambda text: None) == 3
