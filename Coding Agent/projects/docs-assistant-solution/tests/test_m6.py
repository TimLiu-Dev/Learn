import asyncio
import json
import time
from contextlib import asynccontextmanager
from types import SimpleNamespace

import anthropic
import pytest
from conftest import FakePool, make_chunk
from fastapi.testclient import TestClient

from assistant import api, trace as trace_module
from assistant.trace import Trace, cost, percentile

CHUNK = make_chunk("a.md#0", "The branch is cut on Thursday.")


@pytest.fixture
def http(monkeypatch, tmp_path):
    monkeypatch.setattr(trace_module, "FILE", tmp_path / "spans.jsonl")
    monkeypatch.setattr(api, "open_pool", FakePool)
    monkeypatch.setattr(api, "search", lambda db, question, groups: [] if "nothing" in question else [CHUNK])

    def use(pieces, stop="end_turn"):
        calls = []

        @asynccontextmanager
        async def stream(**request):
            calls.append(request)

            async def text_stream():
                for piece in pieces:
                    yield piece

            async def final():
                return SimpleNamespace(stop_reason=stop, usage=SimpleNamespace(input_tokens=100, output_tokens=10))

            yield SimpleNamespace(text_stream=text_stream(), get_final_message=final)

        monkeypatch.setattr(api, "model_client", SimpleNamespace(messages=SimpleNamespace(stream=stream)))
        return calls

    with TestClient(api.app) as test_client:
        test_client.use = use
        test_client.trace = lambda: [json.loads(line) for line in (tmp_path / "spans.jsonl").read_text().splitlines()]
        yield test_client


def ask(http, text="When is the branch cut?", user="demo-employee"):
    response = http.post("/ask", json={"text": text}, headers={"Authorization": f"Bearer {user}"})
    events = [block.split("\n") for block in response.text.strip().split("\n\n")] if response.status_code == 200 else []
    return response, [(lines[0].removeprefix("event: "), json.loads(lines[1].removeprefix("data: "))) for lines in events]


def test_events_of_a_good_answer(http):
    http.use(["On Thurs", "day [1]."])
    _, events = ask(http)
    assert [name for name, _ in events] == ["sources", "text", "text", "done"]
    assert events[0][1] == [{"number": 1, "page": "a.md", "heading": "Page > Part"}]
    assert events[-1][1] == {"known": True, "cited": [1], "problems": []}


def test_no_sources_means_no_model_call(http):
    calls = http.use(["x"])
    _, events = ask(http, "nothing matches")
    assert calls == [] and events[-1] == ("done", {"known": False, "cited": [], "problems": []})
    assert events[1] == ("text", {"text": api.UNKNOWN}) and http.trace()


def test_incomplete_answer_is_an_error(http):
    http.use(["On Thu"], stop="max_tokens")
    name, data = ask(http)[1][-1]
    assert name == "error" and data["message"]


def test_failed_call_is_an_error_for_the_user(http, monkeypatch):
    def fail(**request):
        raise anthropic.APIConnectionError(request=None)

    monkeypatch.setattr(api, "model_client", SimpleNamespace(messages=SimpleNamespace(stream=fail)))
    name, data = ask(http)[1][-1]
    assert name == "error" and data["message"]
    assert any(s["name"] == "chat" and s["error"] == "APIConnectionError" for s in http.trace())


def test_stops_when_the_user_has_left(http):
    http.use(["one ", "two ", "three"])

    async def gone():
        return True

    async def names():
        return [text.split("\n")[0] async for text in api.answer_events("When?", [CHUNK], Trace(), SimpleNamespace(is_disconnected=gone))]

    assert "event: done" not in asyncio.run(names()) and http.trace()


def test_trace_is_saved(http):
    http.use(["Thursday [1]."])
    ask(http)
    spans = {s["name"]: s for s in http.trace()}
    assert spans["chat"]["attributes"]["gen_ai.usage.input_tokens"] == 100 and "search" in spans


def test_login_and_input_are_checked(http):
    http.use(["x"])
    assert ask(http, user="someone")[0].status_code == 401
    assert ask(http, text="")[0].status_code == 422


def test_spans():
    trace = Trace()
    with pytest.raises(ValueError):
        with trace.span("outer") as attributes:
            attributes["a"] = 1
            with trace.span("inner"):
                time.sleep(0.03)
            raise ValueError("x")
    inner, outer = trace.spans
    assert inner["parent"] == outer["id"] and outer["parent"] is None
    assert (inner["error"], outer["error"], outer["attributes"]) == (None, "ValueError", {"a": 1})
    assert 25 <= inner["ms"] <= outer["ms"] < 5000
    with trace.span("next"):
        pass
    assert trace.spans[-1]["parent"] is None


def test_cost_and_percentile():
    chat = {"attributes": {"gen_ai.usage.input_tokens": 2_000_000, "gen_ai.usage.output_tokens": 100_000}}
    assert cost([chat, {"attributes": {}}], 1.0, 5.0) == pytest.approx(2.5)
    assert percentile([5, 1, 3, 2, 4], 0.5) == 3
    assert percentile(list(range(1, 101)), 0.95) == 95 and percentile([7], 0.95) == 7
