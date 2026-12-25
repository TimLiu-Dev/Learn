from types import SimpleNamespace

import pytest
from opentelemetry.sdk.trace import TracerProvider
from opentelemetry.sdk.trace.export import SimpleSpanProcessor
from opentelemetry.sdk.trace.export.in_memory_span_exporter import InMemorySpanExporter
from opentelemetry.trace import SpanKind, StatusCode

from services import telemetry
from services.rag_mcp.answer import AnthropicLlm, GroundedAnswer


@pytest.fixture
def spans(monkeypatch):
    exporter = InMemorySpanExporter()
    provider = TracerProvider()
    provider.add_span_processor(SimpleSpanProcessor(exporter))
    monkeypatch.setattr(telemetry, "tracer", provider.get_tracer("test"))
    return exporter.get_finished_spans


def test_span_has_model_and_token_counts(spans):
    response = SimpleNamespace(
        usage=SimpleNamespace(input_tokens=120, output_tokens=30), content="private answer"
    )
    assert telemetry.traced_model_call("some-model", "acme_logistics", lambda: response) is response
    (span,) = spans()
    assert (span.name, span.kind) == ("chat some-model", SpanKind.CLIENT)
    assert dict(span.attributes) == {
        "gen_ai.operation.name": "chat",
        "gen_ai.provider.name": "anthropic",
        "gen_ai.request.model": "some-model",
        "gen_ai.usage.input_tokens": 120,
        "gen_ai.usage.output_tokens": 30,
        "aegisops.tenant_id": "acme_logistics",
    }


def test_failure_is_recorded_without_customer_text(spans):
    def fail():
        raise TimeoutError("question was: what is Ana's salary?")

    with pytest.raises(TimeoutError):
        telemetry.traced_model_call("m", "acme_logistics", fail)
    (span,) = spans()
    assert span.attributes["error.type"] == "TimeoutError"
    assert span.status.status_code is StatusCode.ERROR
    assert "salary" not in span.to_json()


def test_the_copilot_uses_it(spans):
    answer = GroundedAnswer(status="abstained", answer="Not found.", citations=[])
    usage = SimpleNamespace(input_tokens=5, output_tokens=2)
    response = SimpleNamespace(stop_reason="end_turn", parsed_output=answer, usage=usage)
    client = SimpleNamespace(messages=SimpleNamespace(parse=lambda **_: response))
    AnthropicLlm("globex_health", client, "m").complete("system", "a private question")
    (span,) = spans()
    assert span.attributes["aegisops.tenant_id"] == "globex_health"
    assert "private question" not in span.to_json()
