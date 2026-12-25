"""E5: record what each model call cost and how long it took, without recording what was said."""

from __future__ import annotations

import os
from collections.abc import Callable
from typing import Any

from opentelemetry import trace
from opentelemetry.sdk.trace import TracerProvider
from opentelemetry.sdk.trace.export import ConsoleSpanExporter, SimpleSpanProcessor

tracer = trace.get_tracer("aegisops")


def configure_tracing() -> None:
    """Print finished spans when AEGIS_TRACE=console. Given to you."""
    if os.environ.get("AEGIS_TRACE") == "console":
        provider = TracerProvider()
        provider.add_span_processor(SimpleSpanProcessor(ConsoleSpanExporter()))
        trace.set_tracer_provider(provider)


def traced_model_call(model: str, tenant_id: str, call: Callable[[], Any]) -> Any:
    """Run call() inside a span and return its result.

    Follow the OpenTelemetry GenAI conventions (still in development, so check the names again):
    - span name "chat <model>", kind CLIENT
    - gen_ai.operation.name = "chat", gen_ai.provider.name = "anthropic", gen_ai.request.model
    - after the call: gen_ai.usage.input_tokens and gen_ai.usage.output_tokens from response.usage
    - our own attribute aegisops.tenant_id
    When call() raises: set error.type to the exception's class name and let the exception continue. The exception
    text may contain customer data, so start the span with record_exception=False and
    set_status_on_exception=False, and set an ERROR status without a description yourself.
    Never add the prompt or the answer to the span.
    """
    # >>> your part: E5
    with tracer.start_as_current_span(
        f"chat {model}",
        kind=trace.SpanKind.CLIENT,
        record_exception=False,
        set_status_on_exception=False,
        attributes={
            "gen_ai.operation.name": "chat",
            "gen_ai.provider.name": "anthropic",
            "gen_ai.request.model": model,
            "aegisops.tenant_id": tenant_id,
        },
    ) as span:
        try:
            response = call()
        except Exception as error:
            span.set_attribute("error.type", type(error).__name__)
            span.set_status(trace.StatusCode.ERROR)
            raise
        span.set_attribute("gen_ai.usage.input_tokens", response.usage.input_tokens)
        span.set_attribute("gen_ai.usage.output_tokens", response.usage.output_tokens)
        return response
    # <<< end
