"""python -m pytest -q practice/46-observe            (SOLUTION=1 in front for the solution)"""
import os
import sys
from pathlib import Path

import pytest
from opentelemetry.sdk.trace import TracerProvider
from opentelemetry.sdk.trace.export import SimpleSpanProcessor
from opentelemetry.sdk.trace.export.in_memory_span_exporter import InMemorySpanExporter

here = Path(__file__).parent
sys.path.insert(0, str(here / "solution" if os.environ.get("SOLUTION") else here))
import observe  # noqa: E402

Record = observe.gw.Record


def step(upstream, start, end, error=""):
    return {"upstream": upstream, "model": "real-" + upstream, "start": start, "end": end, "error": error}


def good(**changes):
    """The first server hung for 1 s, the second one answered: first token at 1.5 s, 11 tokens, 2.5 s in total."""
    values = dict(id="r1", key="me", model="main", stream=True, status=200, upstream="z13", prompt_tokens=30, completion_tokens=11, counted=True,
                  steps=[step("mac", 0.0, 1.0, "TimeoutError"), step("z13", 1.0, 1.5)], started_at=1000.0, first_token=1.5, seconds=2.5)
    return Record(**{**values, **changes})


@pytest.mark.parametrize("changes, expected", [
    ({}, "ok"),
    ({"status": 502, "error": "no_server"}, "server"),
    ({"error": "broken after the first token: ReadError"}, "server"),
    ({"status": 429, "error": "too_many_tokens"}, "client"),
    ({"error": "client went away"}, "client"),
])
def test_whose_problem(changes, expected):
    assert observe.result_of(good(**changes)) == expected


def test_metrics():
    metrics = observe.Metrics()
    metrics(good())
    metrics(good(status=401, error="invalid_api_key", key="", model="", upstream="", steps=[], first_token=None, prompt_tokens=0, completion_tokens=0))

    def value(name, **labels):
        return metrics.registry.get_sample_value(name, labels)

    assert value("gateway_requests_total", key="me", model="main", result="ok") == 1
    assert value("gateway_requests_total", key="unknown", model="none", result="client") == 1
    assert value("gateway_tokens_total", key="me", model="main", kind="completion") == 11
    assert value("gateway_failed_tries_total", upstream="mac", reason="TimeoutError") == 1
    assert value("gateway_first_token_seconds_bucket", model="main", upstream="z13", le="1.5") == 1
    assert value("gateway_first_token_seconds_bucket", model="main", upstream="z13", le="1.0") == 0
    assert value("gateway_per_token_seconds_sum", model="main", upstream="z13") == pytest.approx(0.1), "1 second for the 10 tokens after the first"


def spans_of(record):
    exporter, provider = InMemorySpanExporter(), TracerProvider()
    provider.add_span_processor(SimpleSpanProcessor(exporter))
    observe.Traces(provider)(record)
    return {s.name: s for s in exporter.get_finished_spans()}


def test_trace_shows_every_server():
    spans = spans_of(good())
    assert set(spans) == {"chat main", "ask mac", "ask z13"}
    root, mac, z13 = spans["chat main"], spans["ask mac"], spans["ask z13"]
    assert mac.parent.span_id == z13.parent.span_id == root.context.span_id
    assert (mac.end_time - mac.start_time) / 1e9 == pytest.approx(1.0)
    assert (z13.end_time - z13.start_time) / 1e9 == pytest.approx(1.5), "the answer ends with its last token, not with its first"
    assert not mac.status.is_ok and "Timeout" in mac.status.description
    assert z13.attributes["gen_ai.usage.output_tokens"] == 11
    assert [e.name for e in z13.events] == ["first token"]


def test_trace_continues_the_trace_of_the_caller():
    root = spans_of(good(traceparent="00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01"))["chat main"]
    assert f"{root.context.trace_id:032x}" == "0af7651916cd43dd8448eb211c80319c"


def test_no_prompt_in_the_trace():
    names = {name for s in spans_of(good()).values() for name in s.attributes}
    assert not any("message" in n or "prompt" in n for n in names), "the gateway must not send texts of users to the trace store"
