"""Send saved traces to Phoenix, so that you can click through them. Everything stays on this Mac.

    python3.11 -m venv .venv && .venv/bin/pip install -r requirements.txt
    .venv/bin/phoenix serve                                    first terminal, then open http://localhost:6006
    .venv/bin/python to_phoenix.py first --wrong               second terminal: only the wrong runs

The names (gen_ai...) follow the OpenTelemetry conventions for generative AI. In December 2026 their status was still
“Development”, so they can change.
"""
import json
import os
import sys
import time
from pathlib import Path

from opentelemetry import trace
from opentelemetry.exporter.otlp.proto.http.trace_exporter import OTLPSpanExporter
from opentelemetry.sdk.resources import Resource
from opentelemetry.sdk.trace import TracerProvider
from opentelemetry.sdk.trace.export import BatchSpanProcessor
from opentelemetry.trace import Status, StatusCode

name = sys.argv[1]
base = os.environ.get("PHOENIX", "http://localhost:6006")
provider = TracerProvider(resource=Resource.create({"service.name": "shop-agent", "openinference.project.name": name}))
provider.add_span_processor(BatchSpanProcessor(OTLPSpanExporter(f"{base}/v1/traces")))
tracer = trace.get_tracer("run_tests", tracer_provider=provider)
nano = lambda seconds: int(seconds * 1e9)

sent = 0
for line in Path(__file__).with_name("traces").joinpath(f"{name}.jsonl").read_text().splitlines():
    run = json.loads(line)
    if "--wrong" in sys.argv and run["right"]:
        continue
    clock = time.time() - 60  # the trace has only durations, so the start time is not the real one
    parent = tracer.start_span(f"invoke_agent {run['task']}", start_time=nano(clock), attributes={
        "gen_ai.operation.name": "invoke_agent", "gen_ai.agent.name": "shop-agent", "openinference.span.kind": "AGENT",
        "input.value": run["task"], "output.value": run["answer"], "run.right": run["right"], "run.reason": run["reason"]})
    parent.set_status(Status(StatusCode.OK) if run["right"] else Status(StatusCode.ERROR, run["reason"]))
    context = trace.set_span_in_context(parent)
    for s in run["steps"]:
        if s["kind"] == "model":
            span = tracer.start_span("chat", context, start_time=nano(clock), attributes={
                "gen_ai.operation.name": "chat", "openinference.span.kind": "LLM",
                "gen_ai.usage.input_tokens": s["read"], "gen_ai.usage.output_tokens": s["written"],
                "llm.token_count.prompt": s["read"], "llm.token_count.completion": s["written"], "output.value": s["text"] or f"calls {', '.join(s['calls'])}"})
        else:
            span = tracer.start_span(f"execute_tool {s['name']}", context, start_time=nano(clock), attributes={
                "gen_ai.operation.name": "execute_tool", "gen_ai.tool.name": s["name"], "openinference.span.kind": "TOOL",
                "input.value": s["arguments"], "output.value": s["result"]})
            span.set_status(Status(StatusCode.OK if s["ok"] else StatusCode.ERROR))
        clock += s["seconds"]
        span.end(nano(clock))
    parent.end(nano(clock))
    sent += 1
provider.shutdown()
print(f"{sent} runs sent to {base}, project {name}")
