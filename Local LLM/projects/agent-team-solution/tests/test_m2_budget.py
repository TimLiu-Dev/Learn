"""Milestone 2: one budget for all agents, and a trace that survives a crash."""
import json
import os
import time
from concurrent.futures import ThreadPoolExecutor

import pytest
from agent_team import budget
from agent_team.budget import BudgetUsed, Model, Trace
from agent_team.llm import LLMError, Reply


def chat(messages, timeout=600, **options):
    chat.options = {**options, "timeout": timeout}
    return Reply(text="ok", finish="stop", usage={"prompt_tokens": 90, "completion_tokens": 10})


@pytest.fixture
def trace(tmp_path):
    return Trace(tmp_path / "runs" / "x.jsonl")


def test_one_line_for_each_event(trace):
    with ThreadPoolExecutor(8) as pool:
        list(pool.map(lambda n: trace.add("node", name=f"{n}\nä"), range(100)))
    assert len(trace.path.read_text().splitlines()) == 100
    assert sorted(int(r["name"].split("\n")[0]) for r in trace.rows()) == list(range(100))


def test_cut_line(trace):
    trace.add("node", name="one")
    with open(trace.path, "a") as file:
        file.write('{"kind": "mod')
    assert [r["name"] for r in trace.rows()] == ["one"]
    Trace(trace.path).add("node", name="two")  # the next process
    assert [r["name"] for r in trace.rows()] == ["one", "two"]


def test_every_call_is_in_the_trace(trace):
    Model(chat, trace, 1000, 60, {"temperature": 0.6}).as_agent("writer")([], max_tokens=5)
    row = trace.rows()[0]
    assert (row["kind"], row["who"], row["read"], row["written"], row["text"]) == ("model", "writer", 90, 10, "ok")
    assert row["process"] == os.getpid(), "`show` prints the process number of each line"
    assert chat.options["temperature"] == 0.6 and chat.options["max_tokens"] == 5


def test_all_agents_share_the_tokens(trace):
    model = Model(chat, trace, 250, 60)
    one, two = model.as_agent("one"), model.as_agent("two")
    one([]), two([]), one([])
    assert model.left() == 0
    with pytest.raises(BudgetUsed):
        two([])
    assert len(trace.rows()) == 3, "a refused call must not reach the model"


def test_a_new_process_knows_the_old_cost(trace):
    Model(chat, trace, 250, 60).as_agent("one")([])
    assert Model(chat, trace, 250, 60).left() == 150


def test_it_asks_again(trace, monkeypatch):
    """One failure is normal. Three in a row are a real problem."""
    monkeypatch.setattr(budget, "PAUSE", 0)
    errors = [LLMError("HTTP 500"), LLMError("HTTP 500")]
    def sometimes(messages, **options):
        if errors:
            raise errors.pop()
        return chat(messages)
    assert Model(sometimes, trace, 1000, 60).as_agent("one")([]).text == "ok"
    assert [r["kind"] for r in trace.rows()] == ["error", "error", "model"]
    errors += [LLMError("HTTP 500")] * 3
    with pytest.raises(LLMError):
        Model(sometimes, trace, 1000, 60).as_agent("one")([])


def test_time(trace):
    with pytest.raises(BudgetUsed):
        Model(chat, trace, 1000, 0).as_agent("one")([])
    Model(chat, trace, 1000, 20).as_agent("one")([], timeout=600)
    assert chat.options["timeout"] <= 20, "one call may not take longer than the rest of the time"


def test_no_second_try_without_time(trace, monkeypatch):
    monkeypatch.setattr(budget, "PAUSE", 0)
    def hangs(messages, timeout, **options):
        time.sleep(timeout)
        raise LLMError("no answer")
    with pytest.raises(BudgetUsed):
        Model(hangs, trace, 1000, 0.1).as_agent("one")([])


def test_trace_is_json_lines(trace):
    trace.add("node", name="ü\u2028")
    assert json.loads(trace.path.read_text())["name"] == "ü\u2028"
    assert len(trace.rows()) == 1, "splitlines() also cuts at characters like U+2028. Split only at line breaks"
