"""The gateway of Lesson 45, with metrics and traces. Its code does not change: it calls an observer after each request.

    python practice/46-observe/solution/observe.py practice/45-gateway/config.toml --port 9000 --traces http://localhost:6006/v1/traces

Metrics: http://localhost:9100/metrics   (another port, so that clients of the gateway cannot read them)
Set GATEWAY=practice/45-gateway to use your own gateway.py. The default is the solution.
"""
import argparse
import logging
import os
import sys
from pathlib import Path

from opentelemetry.sdk.resources import Resource
from opentelemetry.sdk.trace import TracerProvider
from opentelemetry.sdk.trace.export import BatchSpanProcessor
from opentelemetry.trace import SpanKind, Status, StatusCode, set_span_in_context
from opentelemetry.trace.propagation.tracecontext import TraceContextTextMapPropagator
from prometheus_client import CollectorRegistry, Counter, Gauge, Histogram, start_http_server

LESSONS = next(p for p in Path(__file__).resolve().parents if p.name == "practice")
sys.path.insert(0, os.path.abspath(os.environ.get("GATEWAY", LESSONS / "45-gateway" / "solution")))
import gateway as gw  # noqa: E402

# Seconds. A percentile can only be as exact as these borders, so they are close together around the promise (2 s).
FIRST_TOKEN = (0.1, 0.25, 0.5, 1, 1.5, 2, 3, 5, 10, 20, 40, 90)
PER_TOKEN = (0.005, 0.01, 0.02, 0.03, 0.05, 0.075, 0.1, 0.2, 0.5, 1)


class Metrics:
    """Numbers over all requests. A label must have few different values: never a request id or a prompt."""

    def __init__(self, gateway=None, registry=None):
        self.registry = registry or CollectorRegistry()
        r = {"registry": self.registry}
        self.requests = Counter("gateway_requests_total", "Finished requests", ["key", "model", "result"], **r)
        self.tokens = Counter("gateway_tokens_total", "Tokens", ["key", "model", "kind"], **r)
        self.first_token = Histogram("gateway_first_token_seconds", "Time to the first token", ["model", "upstream"], buckets=FIRST_TOKEN, **r)
        self.per_token = Histogram("gateway_per_token_seconds", "Time for each token after the first", ["model", "upstream"], buckets=PER_TOKEN, **r)
        self.failed_tries = Counter("gateway_failed_tries_total", "Servers that gave no first token", ["upstream", "reason"], **r)
        if gateway:
            active = Gauge("gateway_active_requests", "Requests at a model server now", ["upstream"], **r)
            healthy = Gauge("gateway_upstream_healthy", "1 if the last checks were good", ["upstream"], **r)
            for u in gateway.upstreams.values():
                active.labels(u.name).set_function(lambda u=u: u.active)
                healthy.labels(u.name).set_function(lambda u=u: u.healthy)

    def __call__(self, record):
        key, model = record.key or "unknown", record.model or "none"
        self.requests.labels(key, model, result_of(record)).inc()
        for step in record.steps:
            if step["error"]:
                self.failed_tries.labels(step["upstream"], step["error"]).inc()
        self.tokens.labels(key, model, "prompt").inc(record.prompt_tokens)
        self.tokens.labels(key, model, "completion").inc(record.completion_tokens)
        if record.first_token is not None:
            self.first_token.labels(model, record.upstream).observe(record.first_token)
            if record.completion_tokens > 1:
                self.per_token.labels(model, record.upstream).observe((record.seconds - record.first_token) / (record.completion_tokens - 1))


def result_of(record):
    """ok, client or server: whose problem was it? Only `server` breaks the promise to the users."""
    if record.status >= 500 or record.error.startswith("broken"):
        return "server"
    if record.status >= 400 or record.error:
        return "client"
    return "ok"


class Traces:
    """One trace for each request: a span for the gateway and one for every server that was asked."""

    def __init__(self, provider):
        self.tracer = provider.get_tracer("gateway")

    def __call__(self, record):
        def at(seconds):  # wall clock in nanoseconds, from a monotonic distance
            return int((record.started_at + seconds) * 1e9)

        parent = TraceContextTextMapPropagator().extract({"traceparent": record.traceparent})
        span = self.tracer.start_span(f"chat {record.model}".strip(), context=parent, kind=SpanKind.SERVER, start_time=at(0), attributes={
            "gen_ai.operation.name": "chat",
            "gen_ai.request.model": record.model,
            "gen_ai.request.stream": record.stream,
            "gateway.request_id": record.id,
            "gateway.key": record.key,
            "http.response.status_code": record.status,
        })
        for step in record.steps:
            answered = not step["error"]
            attributes = {"gen_ai.operation.name": "chat", "gen_ai.request.model": step["model"], "gateway.upstream": step["upstream"]}
            if answered:
                attributes |= {"gen_ai.usage.input_tokens": record.prompt_tokens, "gen_ai.usage.output_tokens": record.completion_tokens,
                               "gateway.tokens_are_counted": record.counted}
            child = self.tracer.start_span(f"ask {step['upstream']}", context=set_span_in_context(span), kind=SpanKind.CLIENT,
                                           start_time=at(step["start"]), attributes=attributes)
            if answered and record.first_token is not None:
                child.set_attribute("gen_ai.response.time_to_first_chunk", record.first_token - step["start"])
                child.add_event("first token", timestamp=at(record.first_token))
            if not answered:
                child.set_status(Status(StatusCode.ERROR, step["error"]))
            child.end(at(record.seconds if answered else step["end"]))
        if result_of(record) == "server":
            span.set_status(Status(StatusCode.ERROR, record.error))
        span.end(at(record.seconds))


if __name__ == "__main__":
    import uvicorn
    from opentelemetry.exporter.otlp.proto.http.trace_exporter import OTLPSpanExporter

    parser = argparse.ArgumentParser()
    parser.add_argument("config")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=9000)
    parser.add_argument("--metrics-host", default="127.0.0.1")
    parser.add_argument("--metrics-port", type=int, default=9100)
    parser.add_argument("--traces", help="address for traces, for example http://localhost:6006/v1/traces")
    a = parser.parse_args()
    logging.basicConfig(level=logging.INFO, format="%(message)s")
    logging.getLogger("httpx").setLevel(logging.WARNING)

    observers = []
    app = gw.create_app(gw.load(a.config), observers)
    metrics = Metrics(app.state.gateway)
    observers.append(metrics)
    start_http_server(a.metrics_port, a.metrics_host, metrics.registry)
    if a.traces:
        provider = TracerProvider(resource=Resource({"service.name": "gateway", "openinference.project.name": "gateway"}))
        provider.add_span_processor(BatchSpanProcessor(OTLPSpanExporter(endpoint=a.traces)))
        observers.append(Traces(provider))
    uvicorn.run(app, host=a.host, port=a.port, log_level="warning")
