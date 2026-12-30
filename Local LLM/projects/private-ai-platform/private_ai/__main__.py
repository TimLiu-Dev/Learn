"""The commands. Finished, nothing to do here.

    python -m private_ai init --model-url http://localhost:8000/v1 --model NAME     writes platform.toml and .env, prints the keys once
    python -m private_ai web                     gateway, documents, jobs and page
    python -m private_ai worker                  runs the jobs; needs the variable PLATFORM_JOBS_KEY from .env
    python -m private_ai key anna.phone          one more key: person, dot, device
    python -m private_ai fake-model --port 8500  a model server without a model
"""
import argparse
import logging
import os
import secrets
import sys
from pathlib import Path
from urllib.parse import urlparse

from .config import load


def new_key():
    from .parts.gateway import hash_key
    key = "sk-" + secrets.token_urlsafe(32)
    return key, hash_key(key)


def init(a):
    target, env = Path(a.config), Path(a.config).with_name(".env")
    if target.exists() or env.exists():
        sys.exit(f"{target} or {env} exists already.")
    text = Path(__file__).parent.parent.joinpath("platform.example.toml").read_text(encoding="utf-8")
    keys = {name: new_key() for name in ("anna.ipad", "ben.mac", "jobs")}
    for old, new in {"MODEL-URL": a.model_url, "MODEL-NAME": a.model, **{f"HASH-{name}": hashed for name, (_, hashed) in keys.items()}}.items():
        text = text.replace(old, new)
    if a.fake_embeddings:
        text = text.replace("[embeddings]\n", f'[embeddings]\nserver = "{a.model_url}"\nserver_model = "fake"\n')
    target.write_text(text, encoding="utf-8")
    with open(os.open(env, os.O_WRONLY | os.O_CREAT, 0o600), "w") as file:  # only you may read it
        file.write(f"PLATFORM_JOBS_KEY={keys['jobs'][0]}\n")
    print("These keys are shown only once. Put them into your password manager.")
    for name in ("anna.ipad", "ben.mac"):
        print(f"  {name:<10} {keys[name][0]}")


def web(a):
    import uvicorn
    from prometheus_client import Gauge, start_http_server

    from .app import create
    from .documents import Documents
    from .jobs import Jobs
    from .parts.embedder import Embedder
    from .parts.observe import Metrics, Traces

    config = load(a.config)
    documents = Documents(config.documents, config.data / "search.sqlite", lambda: Embedder(**config.embeddings))
    print(f"{documents.index()} chunks in the search index", flush=True)
    jobs, observers = Jobs(config.data / "jobs.sqlite", config.open_jobs), []
    app = create(config, documents, jobs, observers)
    metrics = Metrics(app.state.gateway)
    observers.append(metrics)
    if a.traces:
        from opentelemetry.exporter.otlp.proto.http.trace_exporter import OTLPSpanExporter
        from opentelemetry.sdk.resources import Resource
        from opentelemetry.sdk.trace import TracerProvider
        from opentelemetry.sdk.trace.export import BatchSpanProcessor
        provider = TracerProvider(resource=Resource({"service.name": "private-ai", "openinference.project.name": "private-ai"}))
        provider.add_span_processor(BatchSpanProcessor(OTLPSpanExporter(endpoint=a.traces)))
        observers.append(Traces(provider))
    count = Gauge("platform_jobs", "Jobs by status", ["status"], registry=metrics.registry)
    for status in ("queued", "running", "waiting", "failed"):
        count.labels(status).set_function(lambda status=status: jobs.count(status))
    Gauge("platform_worker_silence_seconds", "Time since the last change of the running job, or of the oldest queued job if none runs",
          registry=metrics.registry).set_function(jobs.longest_silence)
    start_http_server(a.metrics_port, a.host, metrics.registry)  # its own port: users cannot read it at the public address
    print(f"Ready: {config.address}   metrics: port {a.metrics_port}", flush=True)
    uvicorn.run(app, host=a.host, port=urlparse(config.address).port, log_level="warning")


def worker(a):
    from .worker import Worker
    key = os.environ.get("PLATFORM_JOBS_KEY") or sys.exit("Set PLATFORM_JOBS_KEY, for example with: set -a; source .env")
    try:
        worker = Worker(load(a.config), key)
    except BlockingIOError:
        sys.exit("Another worker runs already.")
    print("The worker waits for jobs.", flush=True)
    worker.run()


def main():
    parser = argparse.ArgumentParser(prog="private_ai", description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--config", default="platform.toml")
    commands = parser.add_subparsers(dest="command", required=True)
    start = commands.add_parser("init")
    start.add_argument("--model-url", default="http://localhost:8000/v1")
    start.add_argument("--model", required=True)
    start.add_argument("--fake-embeddings", action="store_true", help="for the demo with the fake model server")
    public = commands.add_parser("web")
    public.add_argument("--host", default="127.0.0.1", help="0.0.0.0 only inside a container")
    public.add_argument("--metrics-port", type=int, default=9100)
    public.add_argument("--traces", help="for example http://localhost:6006/v1/traces")
    commands.add_parser("worker")
    commands.add_parser("key").add_argument("name")
    fake = commands.add_parser("fake-model")
    fake.add_argument("--host", default="127.0.0.1")
    fake.add_argument("--port", type=int, default=8500)
    a = parser.parse_args()
    logging.basicConfig(level=logging.INFO, format="%(message)s")
    logging.getLogger("httpx").setLevel(logging.WARNING)
    if a.command == "key":
        key, hashed = new_key()
        print(f'Give this key to {a.name}. It is not stored anywhere:\n  {key}\n\n[keys."{a.name}"]\nsha256 = "{hashed}"\n'
              'models = ["main"]\nrequests_per_minute = 20\ntokens_per_minute = 60000')
    elif a.command == "fake-model":
        from .fake_model import FakeModel
        FakeModel(a.host, a.port, delay=0.2).thread.join()
    else:
        {"init": init, "web": web, "worker": worker}[a.command](a)


if __name__ == "__main__":
    main()
