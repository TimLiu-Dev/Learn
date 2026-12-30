"""Give the same tasks to several harnesses, with the same local model, and check the results.

    python3.11 practice/28-harnesses/compare.py --list
    python3.11 practice/28-harnesses/compare.py --harness mini pi --task fix-discount
    python3.11 practice/28-harnesses/compare.py --harness mini pi opencode claude --runs 3

Every run gets an empty HOME, so your own settings are neither used nor changed. macOS keeps the
programs of a run (sandbox-exec) from the internet, from your files (writing) and from the checks (reading).
A small counting server sits between harness and model, so all harnesses are measured in the same way.
Results are added to results.jsonl.
"""
import argparse
import http.client
import http.server
import json
import os
import shutil
import signal
import subprocess
import sys
import tempfile
import threading
import time
import urllib.parse
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
from llm import models

BASE = os.environ.get("LLM_BASE", "http://localhost:8000/v1").rstrip("/")
CONTEXT, OUTPUT = 65536, 16384


# The counting server: it passes every request on, and reads the token counts in the answers.
class Counter(http.server.BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.0"

    def do_POST(self):
        body = self.rfile.read(int(self.headers["Content-Length"]))
        target = urllib.parse.urlsplit(BASE)
        server = http.client.HTTPConnection(target.hostname, target.port, timeout=600)
        keep = {k: v for k, v in self.headers.items() if k.lower() not in ("host", "content-length", "accept-encoding", "connection")}
        if os.environ.get("LLM_KEY"):
            keep["Authorization"] = f"Bearer {os.environ['LLM_KEY']}"
        server.request("POST", self.path, body, keep)
        answer = server.getresponse()
        self.send_response(answer.status)
        self.send_header("Content-Type", answer.getheader("Content-Type", "application/json"))
        self.end_headers()
        counts = {"read": 0, "written": 0, "cached": 0}
        for line in answer:
            self._count(line, counts)
            try:
                self.wfile.write(line)
                self.wfile.flush()
            except OSError:  # the harness was stopped
                break
        server.close()
        if answer.status == 200 and "count_tokens" not in self.path:
            self.server.requests.append(counts)

    do_GET = lambda self: self.send_error(404)

    def _count(self, line, counts):
        try:
            event = json.loads(line.removeprefix(b"data: "))
        except ValueError:
            return
        # OpenAI: usage in the event. Anthropic: usage in message_start and in message_delta.
        usage = event.get("usage") or (event.get("message") or {}).get("usage") or {}
        details = usage.get("prompt_tokens_details") or {}
        cached = details.get("cached_tokens") or usage.get("cache_read_input_tokens") or 0
        read = usage.get("prompt_tokens") or sum(usage.get(k) or 0 for k in ("input_tokens", "cache_creation_input_tokens", "cache_read_input_tokens"))
        for key, value in (("read", read), ("cached", cached), ("written", usage.get("completion_tokens") or usage.get("output_tokens") or 0)):
            counts[key] = max(counts[key], value)

    def log_message(self, *args):
        pass


# One function for each harness: write its settings into the empty HOME, return command and extra environment.
def mini(home, model, url):
    return [sys.executable, "-B", str(HERE / "mini.py")], {"LLM_BASE": f"{url}/v1", "LLM_MODEL": model}


def pi(home, model, url):
    write_json(home / ".pi/agent/models.json", {"providers": {"local": {
        "baseUrl": f"{url}/v1", "api": "openai-completions", "apiKey": "x",
        "models": [{"id": model, "reasoning": True, "contextWindow": CONTEXT, "maxTokens": OUTPUT}]}}})
    return ["pi", "--provider", "local", "--model", model, "--no-session", "--offline", "-p"], {}


def opencode(home, model, url):
    write_json(home / ".config/opencode/opencode.json", {
        "$schema": "https://opencode.ai/config.json", "model": f"local/{model}", "small_model": f"local/{model}",
        "autoupdate": False, "share": "disabled",
        "provider": {"local": {"npm": "@ai-sdk/openai-compatible", "name": "Local", "options": {"baseURL": f"{url}/v1", "apiKey": "x"},
                               "models": {model: {"name": "local", "limit": {"context": CONTEXT, "output": OUTPUT}}}}}})
    return ["opencode", "run", "--model", f"local/{model}"], {}


def claude(home, model, url):
    return ["claude", "--permission-mode", "acceptEdits", "--allowedTools", "Bash,Edit,Write,Read,Glob,Grep", "-p"], {
        "ANTHROPIC_BASE_URL": url, "ANTHROPIC_AUTH_TOKEN": "x", "ANTHROPIC_MODEL": model,
        **{f"ANTHROPIC_DEFAULT_{size}_MODEL": model for size in ("OPUS", "SONNET", "HAIKU")},
        "CLAUDE_CODE_MAX_CONTEXT_TOKENS": str(CONTEXT), "CLAUDE_CODE_MAX_OUTPUT_TOKENS": str(OUTPUT),
        "CLAUDE_CODE_ATTRIBUTION_HEADER": "0", "CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC": "1",
        "CLAUDE_CODE_TMPDIR": str(home.parent)}  # its shell tool writes here, and the sandbox forbids /tmp


HARNESSES = {"mini": mini, "pi": pi, "opencode": opencode, "claude": claude}


def write_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value))


def sandbox(folder, hide_checks):
    """macOS rules: no internet, write only into the temporary folder, and (for the harness) do not read the tasks."""
    rules = ["(version 1)", "(allow default)",
             "(deny network-outbound (remote ip))",
             '(deny network-outbound (literal "/private/var/run/mDNSResponder"))',  # no name lookups: a name can carry data out
             '(allow network-outbound (remote ip "localhost:*"))',  # the last matching rule wins, so this stands after the two others
             "(deny file-write*)", f'(allow file-write* (subpath "{folder}") (subpath "/dev"))']
    if hide_checks:
        rules.append(f'(deny file-read* (subpath "{HERE / "tasks"}") (literal "{HERE / "results.jsonl"}"))')
    return ["sandbox-exec", "-p", "\n".join(rules)]


def run_once(harness, task, model, seconds):
    folder = Path(tempfile.mkdtemp(prefix="harness-")).resolve()
    home, work = folder / "home", folder / "work"
    home.mkdir()
    shutil.copytree(HERE / "tasks" / task / "start", work)
    server = http.server.ThreadingHTTPServer(("127.0.0.1", 0), Counter)
    server.requests = []
    threading.Thread(target=server.serve_forever, daemon=True).start()
    try:
        command, extra = HARNESSES[harness](home, model, f"http://127.0.0.1:{server.server_port}")
        env = {"PATH": os.environ["PATH"], "HOME": str(home), "TMPDIR": str(folder), "TERM": "dumb", "LANG": "en_US.UTF-8", "PYTHONDONTWRITEBYTECODE": "1", **extra}
        prompt = (HERE / "tasks" / task / "prompt.md").read_text().strip()
        start = time.monotonic()
        with open(folder / "log.txt", "w") as log:
            process = subprocess.Popen([*sandbox(folder, True), *command, prompt], cwd=work, env=env, stdin=subprocess.DEVNULL,
                                       stdout=log, stderr=log, start_new_session=True)
            try:
                code = process.wait(timeout=seconds)
                end = "finished" if code == 0 else f"exit code {code}: {(folder / 'log.txt').read_text()[-300:].strip()}"
            except subprocess.TimeoutExpired:
                end = f"stopped after {seconds} s"
        try:
            os.killpg(process.pid, signal.SIGKILL)  # also the programs that the harness started
        except ProcessLookupError:
            pass
        process.wait()
        used = time.monotonic() - start
        # The code of the model runs in the check too, so the check also stays in the sandbox.
        check = subprocess.run([*sandbox(folder, False), sys.executable, "-B", str(HERE / "tasks" / task / "check.py"), str(work)],
                               env=env, capture_output=True, text=True, timeout=60)
        why = "" if check.returncode == 0 else (check.stderr.strip().splitlines() or ["check failed"])[-1]
        r = server.requests
        return {"harness": harness, "task": task, "model": model, "passed": check.returncode == 0, "why": why[:200], "end": end,
                "seconds": round(used, 1), "requests": len(r), "first_prompt": max((x["read"] for x in r[:2]), default=0),
                "read": sum(x["read"] for x in r), "cached": sum(x["cached"] for x in r), "written": sum(x["written"] for x in r)}
    finally:
        server.shutdown()
        shutil.rmtree(folder, ignore_errors=True)


def main():
    tasks = sorted(p.name for p in (HERE / "tasks").iterdir())
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--list", action="store_true", help="show tasks and installed harnesses")
    parser.add_argument("--harness", nargs="+", choices=HARNESSES, default=["mini"])
    parser.add_argument("--task", nargs="+", choices=tasks, default=tasks)
    parser.add_argument("--runs", type=int, default=1)
    parser.add_argument("--model")
    parser.add_argument("--seconds", type=int, default=300, help="time limit for one run")
    args = parser.parse_args()
    if args.list:
        print("tasks:    ", ", ".join(tasks))
        print("harnesses:", ", ".join(h for h in HARNESSES if h == "mini" or shutil.which(h)))
        return
    model = args.model or os.environ.get("LLM_MODEL") or models()[0]
    rows = []
    for run in range(1, args.runs + 1):  # one round after the other, so a slow moment hits every harness
        for task in args.task:
            for harness in args.harness:
                row = {"run": run, **run_once(harness, task, model, args.seconds)}
                rows.append(row)
                with open(HERE / "results.jsonl", "a") as file:
                    file.write(json.dumps(row) + "\n")
                print(f"{run} {task:<16} {harness:<9} {'pass' if row['passed'] else 'FAIL'} {row['seconds']:>6} s  "
                      f"{row['requests']:>3} requests  first prompt {row['first_prompt']:>6}  read {row['read']:>7}  wrote {row['written']:>6}  "
                      f"{row['why'] or ''} {'' if row['end'] == 'finished' else row['end']}", flush=True)
    print(f"\n{'harness':<9} {'passed':>8} {'seconds':>8} {'read':>9} {'written':>8}   (sums)")
    for harness in args.harness:
        mine = [r for r in rows if r["harness"] == harness]
        print(f"{harness:<9} {sum(r['passed'] for r in mine):>4}/{len(mine):<3} {sum(r['seconds'] for r in mine):>8.0f} "
              f"{sum(r['read'] for r in mine):>9} {sum(r['written'] for r in mine):>8}")


if __name__ == "__main__":
    main()
