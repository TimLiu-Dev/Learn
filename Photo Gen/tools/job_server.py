"""A small, safe job API in front of ComfyUI. Clients send a prompt and get a job, never your workflow or server.

Type PROMPT as the prompt text in ComfyUI, export with File > Export Workflow (API), then
  JOB_KEY=choose-a-long-secret python tools/job_server.py workflow_api.json

  curl -X POST localhost:8300/jobs -H "Authorization: Bearer $JOB_KEY" -H "Idempotency-Key: order-1" \
       -d '{"prompt": "a red cup on a table", "seed": 7}'
  curl localhost:8300/jobs/<id> -H "Authorization: Bearer $JOB_KEY"
  curl localhost:8300/jobs/<id>/image -H "Authorization: Bearer $JOB_KEY" -o result.png

Optional: WEBHOOK_URL and WEBHOOK_SECRET. The server then sends a signed message when a job ends.
"""
import argparse
import hashlib
import hmac
import json
import os
import sqlite3
import threading
import time
import urllib.parse
import urllib.request
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

import websocket

from comfy_sweep import run, set_seed

KEY = os.environ.get("JOB_KEY", "")
lock = threading.Lock()  # one writer at a time
wake = threading.Event()


def sql(query, *values):
    with lock, sqlite3.connect(a.out / "jobs.db") as db:
        db.row_factory = sqlite3.Row
        rows = [dict(r) for r in db.execute(query, values).fetchall()]
    db.close()
    return rows


def create(key, prompt, seed):
    """Same key, same job. A client can retry after a lost connection without paying twice."""
    with lock, sqlite3.connect(a.out / "jobs.db", isolation_level="IMMEDIATE") as db:
        old = db.execute("SELECT id, prompt, seed FROM jobs WHERE key = ?", (key,)).fetchone()
        if old:
            return (202, {"id": old[0]}) if old[1:] == (prompt, seed) else (409, {"error": "key used for another job"})
        today = db.execute("SELECT count(*) FROM jobs WHERE created > ?", (time.time() - 86400,)).fetchone()[0]
        if today >= a.daily_limit:
            return 429, {"error": "daily limit reached"}
        job = uuid.uuid4().hex
        db.execute("INSERT INTO jobs VALUES (?, ?, ?, ?, 'queued', '', ?)", (job, key, prompt, seed, time.time()))
    wake.set()
    return 202, {"id": job}


def render(job):
    graph = json.loads(Path(a.workflow).read_text())
    for node in graph.values():
        for name, value in node["inputs"].items():
            if value == "PROMPT":
                node["inputs"][name] = job["prompt"]
    set_seed(graph, job["seed"])
    client = str(uuid.uuid4())
    ws = websocket.create_connection(f"ws://{a.server}/ws?clientId={client}", timeout=a.timeout)
    try:
        outputs = run(a.server, ws, client, graph)
    finally:
        ws.close()
    image = next(i for n in outputs.values() for i in n.get("images", []) if i["type"] == "output")
    data = urllib.request.urlopen(f"http://{a.server}/view?" + urllib.parse.urlencode(image)).read()
    (a.out / f"{job['id']}.png").write_bytes(data)


def notify(job, state):
    url = os.environ.get("WEBHOOK_URL")  # set by you, never by the client
    if not url:
        return
    body = json.dumps({"id": job["id"], "state": state, "sent": int(time.time())}).encode()
    signature = hmac.new(os.environ["WEBHOOK_SECRET"].encode(), body, hashlib.sha256).hexdigest()
    req = urllib.request.Request(url, body, {"Content-Type": "application/json", "X-Signature": signature})
    for wait in (1, 5, 0):
        try:
            return urllib.request.urlopen(req, timeout=10).close()
        except OSError:
            time.sleep(wait)
    print("webhook failed for", job["id"])


def worker():
    sql("UPDATE jobs SET state = 'queued' WHERE state = 'running'")  # left over from a crash
    while True:
        for job in sql("SELECT * FROM jobs WHERE state = 'queued' ORDER BY created LIMIT 1"):
            sql("UPDATE jobs SET state = 'running' WHERE id = ?", job["id"])
            state, error = "done", ""
            try:
                render(job)
            except (Exception, SystemExit) as e:  # one bad job must not stop the queue
                state, error = "failed", str(e) or type(e).__name__
            sql("UPDATE jobs SET state = ?, error = ? WHERE id = ?", state, error, job["id"])
            print(job["id"], state, error)
            notify(job, state)
            break
        else:
            wake.wait(5)
            wake.clear()


class Api(BaseHTTPRequestHandler):
    def reply(self, status, data, kind="application/json"):
        body = data if isinstance(data, bytes) else json.dumps(data).encode()
        self.send_response(status)
        self.send_header("Content-Type", kind)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def allowed(self):
        sent = self.headers.get("Authorization", "").encode()
        ok = hmac.compare_digest(sent, f"Bearer {KEY}".encode())
        if not ok:
            self.reply(401, {"error": "wrong or missing key"})
        return ok

    def do_POST(self):
        if not self.allowed():
            return
        size = self.headers.get("Content-Length", "")
        if self.path != "/jobs" or not size.isdigit() or int(size) > 10_000:
            return self.reply(400, {"error": "send up to 10 KB to /jobs"})
        try:
            body = json.loads(self.rfile.read(int(size)))
            prompt, seed = body["prompt"], body.get("seed", 1)
            key = self.headers["Idempotency-Key"]
            valid = isinstance(prompt, str) and 0 < len(prompt) <= 2000 and type(seed) is int and 0 <= seed < 2**32 and key
        except (ValueError, KeyError, TypeError, AttributeError):
            valid = False
        if not valid:
            return self.reply(400, {"error": "need an Idempotency-Key header, a prompt, and a whole-number seed"})
        self.reply(*create(key, prompt, seed))

    def do_GET(self):
        if not self.allowed():
            return
        parts = self.path.strip("/").split("/")
        jobs = sql("SELECT id, state, error FROM jobs WHERE id = ?", parts[1]) if parts[0] == "jobs" and len(parts) > 1 else []
        if not jobs or parts[2:] not in ([], ["image"]):
            return self.reply(404, {"error": "not found"})
        if len(parts) == 2:
            return self.reply(200, {"id": jobs[0]["id"], "state": jobs[0]["state"]})  # details stay in your log
        if jobs[0]["state"] != "done":
            return self.reply(409, {"error": "not ready"})
        self.reply(200, (a.out / f"{jobs[0]['id']}.png").read_bytes(), "image/png")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("workflow")
    ap.add_argument("--out", type=Path, default=Path("outputs/jobs"))
    ap.add_argument("--server", default="127.0.0.1:8188", help="ComfyUI address")
    ap.add_argument("--port", type=int, default=8300)
    ap.add_argument("--daily-limit", type=int, default=50)
    ap.add_argument("--timeout", type=int, default=600, help="seconds without news from ComfyUI")
    a = ap.parse_args()
    if len(KEY) < 16:
        raise SystemExit("Set JOB_KEY to a secret of at least 16 characters.")
    a.out.mkdir(parents=True, exist_ok=True)
    sql("CREATE TABLE IF NOT EXISTS jobs (id TEXT PRIMARY KEY, key TEXT UNIQUE, prompt TEXT, seed INT, state TEXT, error TEXT, created REAL)")
    threading.Thread(target=worker, daemon=True).start()
    print(f"http://127.0.0.1:{a.port}/jobs")
    ThreadingHTTPServer(("127.0.0.1", a.port), Api).serve_forever()
