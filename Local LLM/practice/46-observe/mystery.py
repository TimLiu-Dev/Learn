"""Four slow or bad answers. Find the reason of each one in its trace.

1. Start Phoenix (see the lesson), then:   python practice/46-observe/mystery.py
2. Open http://localhost:6006, project "gateway". Write the reason next to each request.
3. Compare:                                python practice/46-observe/mystery.py --answers

It uses two fake model servers, so it needs no model. It takes about 15 seconds. SOLUTION=1 uses the solution of observe.py.
"""
import os
import sys
import threading
import time
from pathlib import Path

ANSWERS = """
A: The first server (mac) never sent a token. After 4 seconds the gateway asked z13, which was quick.
   Repair the server, or shorten first_token_timeout.
B: The right server answered, but its first token came after 3.5 seconds: a queue or a long prompt.
   From here the two look the same. Now you need the metrics of the model server.
C: The first token came at once, but each token needed 0.15 seconds. The machine is overloaded, or the model is too big for it.
D: The server stopped after three tokens. The status code is 200, so a dashboard of status codes shows nothing.
"""
if "--answers" in sys.argv:
    sys.exit(print(ANSWERS))

here = Path(__file__).parent
sys.path[:0] = [str(here / "solution" if os.environ.get("SOLUTION") else here), str(here.parent / "45-gateway")]
import httpx  # noqa: E402
import uvicorn  # noqa: E402
from fake_upstream import create_fake  # noqa: E402
from opentelemetry.exporter.otlp.proto.http.trace_exporter import OTLPSpanExporter  # noqa: E402
from opentelemetry.sdk.resources import Resource  # noqa: E402
from opentelemetry.sdk.trace import TracerProvider  # noqa: E402
from opentelemetry.sdk.trace.export import SimpleSpanProcessor  # noqa: E402

import observe  # noqa: E402

provider = TracerProvider(resource=Resource({"service.name": "gateway", "openinference.project.name": "gateway"}))
provider.add_span_processor(SimpleSpanProcessor(OTLPSpanExporter(endpoint=os.environ.get("TRACES", "http://localhost:6006/v1/traces"))))


def serve(app, port):
    server = uvicorn.Server(uvicorn.Config(app, port=port, log_level="critical"))
    threading.Thread(target=server.run, daemon=True).start()
    while not server.started:
        time.sleep(0.02)


mac, z13 = create_fake("mac", tokens=20), create_fake("z13", tokens=20)
serve(mac, 8191)
serve(z13, 8192)
targets = [{"upstream": "mac", "model": "real-mac"}, {"upstream": "z13", "model": "real-z13"}]
config = {
    "gateway": {"first_token_timeout": 4, "health_every": 60},
    "upstreams": {"mac": {"url": "http://localhost:8191/v1"}, "z13": {"url": "http://localhost:8192/v1"}},
    "models": {"main": {"targets": targets}, "small": {"targets": targets[1:]}},
    "keys": {"me": {"sha256": observe.gw.hash_key("sk-me"), "models": ["main", "small"], "requests_per_minute": 60, "tokens_per_minute": 60000}},
}
serve(observe.gw.create_app(config, [observe.Traces(provider)]), 8190)


def ask(letter, model, **behaviour):
    for fake in (mac, z13):
        fake.state.fake.update({"mode": "ok", "first": 0.1, "gap": 0.01})
    (z13 if model == "small" else mac).state.fake.update(behaviour)
    start = time.monotonic()
    answer = httpx.post("http://localhost:8190/v1/chat/completions", headers={"Authorization": "Bearer sk-me"}, timeout=60,
                        json={"model": model, "stream": True, "messages": [{"role": "user", "content": "hello"}]})
    print(f"{letter}: HTTP {answer.status_code}, {time.monotonic() - start:.1f} s, request {answer.headers.get('x-request-id')}")


ask("A", "main", mode="hang")
ask("B", "small", first=3.5)
ask("C", "main", gap=0.15)
ask("D", "main", mode="die_late")
time.sleep(1)  # the last trace needs a moment
print("Now open the traces and explain each one.")
