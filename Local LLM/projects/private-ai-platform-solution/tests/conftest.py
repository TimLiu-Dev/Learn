"""A complete platform on free ports, with a fake model server and three small documents. Finished."""
import json
import logging
import socket
import threading
import time
from types import SimpleNamespace

import httpx
import pytest
import uvicorn
from private_ai.app import create
from private_ai.config import load
from private_ai.documents import Documents
from private_ai.fake_model import FakeModel
from private_ai.jobs import Jobs
from private_ai.parts.embedder import Embedder
from private_ai.parts.gateway import hash_key
from private_ai.worker import Worker

SECRET = "Ben earns 61400 euros"  # only anna may read it
JOBS_KEY = "sk-jobs"


@pytest.fixture
def fake():
    fake = FakeModel()
    yield fake
    fake.close()


@pytest.fixture
def folder(tmp_path, fake):
    documents = tmp_path / "documents"
    for name, text in {"services/billing.md": "# Billing\n\nOwner: team Harbor. The timeout of billing is 4000 ms.",
                       "services/mail.md": "# Mail\n\nOwner: team Lantern. The timeout of mail is 6000 ms.",
                       "people/salaries.md": f"# Salaries\n\n{SECRET} per year.",
                       "unknown/draft.md": "# Draft\n\nNo rule in access.json names this salaries document."}.items():
        (documents / name).parent.mkdir(parents=True, exist_ok=True)
        (documents / name).write_text(text)
    (documents / "access.json").write_text(json.dumps({"services/": ["*"], "people/": ["anna"], "access.json": ["*"]}))
    with socket.socket() as s:
        s.bind(("127.0.0.1", 0))
        port = s.getsockname()[1]
    keys = "".join(f'[keys."{name}"]\nsha256 = "{hash_key("sk-" + name)}"\nmodels = ["{model}"]\nrequests_per_minute = {limit}\ntokens_per_minute = 1_000_000\n'
                   for name, model, limit in (("anna.ipad", "main", 100), ("anna.mac", "main", 100), ("ben.mac", "main", 100), ("slow.mac", "main", 1), ("jobs", "team", 1000)))
    (tmp_path / "platform.toml").write_text(f"""
[platform]
address = "http://127.0.0.1:{port}"
documents = "documents"
data = "data"
published = "published"
open_jobs = 3
[embeddings]
server = "{fake.base}"
server_model = "fake"
[team]
workers = 2
rounds = 2
tokens = 80_000
seconds = 60
turns = 6
reply_tokens = 500
request = {{}}
[gateway]
health_every = 60
[upstreams.people]
url = "{fake.base}"
max_active = 4
[upstreams.team]
url = "{fake.base}"
max_active = 2
[models.main]
targets = [{{ upstream = "people", model = "real-main" }}]
[models.team]
targets = [{{ upstream = "team", model = "real-team" }}]
{keys}""")
    return tmp_path


@pytest.fixture
def config(folder):
    return load(folder / "platform.toml")


@pytest.fixture
def jobs(config):
    return Jobs(config.data / "jobs.sqlite", config.open_jobs)


@pytest.fixture
def platform(config, jobs, caplog):
    """The web process, but in a thread. platform.get("anna.ipad", "/api/me") sends a request with the key of this device."""
    caplog.set_level(logging.INFO)
    documents = Documents(config.documents, config.data / "search.sqlite", lambda: Embedder(**config.embeddings))
    documents.index()
    records = []
    app = create(config, documents, jobs, [records.append])
    server = uvicorn.Server(uvicorn.Config(app, port=int(config.address.rpartition(":")[2]), log_level="critical", timeout_graceful_shutdown=1))
    thread = threading.Thread(target=server.run, daemon=True)
    thread.start()
    while not server.started:
        time.sleep(0.01)

    def request(method, device, path, **more):
        headers = {**({"Authorization": f"Bearer sk-{device}"} if device else {}), **more.pop("headers", {})}
        return httpx.request(method, config.address + path, headers=headers, timeout=20, **more)

    yield SimpleNamespace(documents=documents, records=records, app=app,
                          get=lambda device, path, **more: request("GET", device, path, **more),
                          post=lambda device, path, json=None, **more: request("POST", device, path, json=json, **more))
    server.should_exit = True
    thread.join(5)


@pytest.fixture
def worker(config, platform):
    worker = Worker(config, JOBS_KEY)
    yield worker
    worker.lock.close()
