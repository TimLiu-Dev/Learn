"""Breaks things on purpose, and measures what users feel.

    python practice/50-drills/drill.py all
    python practice/50-drills/drill.py hang --guarded       with the circuit breaker of guards.py

Every drill starts a gateway and two fake model servers, sends 3 requests per second for 30 seconds,
breaks something at second 5 and repairs it at second 20. "mac" can serve 5 requests per second, "z13" only 1.4.
The promise: the first token in 1.5 seconds, and a complete answer.

    .  all good    s  somebody got 503 at once    X  somebody waited too long, or got a broken answer
"""
import argparse
import asyncio
import collections
import contextlib
import os
import resource
import subprocess
import sys
import tempfile
import time
from pathlib import Path

import httpx

here = Path(__file__).parent
part = "solution" if os.environ.get("SOLUTION") else ""
sys.path.insert(0, str(here.parent / "45-gateway" / part))
from gateway import hash_key  # noqa: E402

MAC, Z13, GATEWAY = 8111, 8112, 9011
BREAK, REPAIR, END = 5, 20, 30
CONFIG = f"""
[gateway]
first_token_timeout = 3
gap_timeout = 2
health_every = 2
[upstreams.mac]
url = "http://127.0.0.1:{MAC}/v1"
max_active = 4
[upstreams.z13]
url = "http://127.0.0.1:{Z13}/v1"
max_active = 2
[models.main]
targets = [{{ upstream = "mac", model = "m" }}, {{ upstream = "z13", model = "m" }}]
[keys.drill]
sha256 = "{hash_key('sk-drill')}"
models = ["main"]
requests_per_minute = 100000
tokens_per_minute = 100000000
"""


class Drill:
    """The normal day. Each drill below changes one thing."""
    def __init__(self, folder, script):
        self.folder, self.script, self.processes, self.results, self.rate = folder, script, {}, [], 3

    def start(self, name, *command, limit_files=None):
        def limit():
            if limit_files:
                resource.setrlimit(resource.RLIMIT_FSIZE, (limit_files, limit_files))
        log = open(self.folder / f"{name}.log", "ab")
        self.processes[name] = subprocess.Popen([sys.executable, "-B", *map(str, command)], stdout=log, stderr=log, preexec_fn=limit)

    def start_mac(self):
        self.start("mac", here.parent / "45-gateway" / "fake_upstream.py", "--port", MAC, "--name", "mac", "--first", 0.2, "--gap", 0.02, "--tokens", 30)

    def start_all(self):
        self.start_mac()
        self.start("z13", here.parent / "45-gateway" / "fake_upstream.py", "--port", Z13, "--name", "z13", "--first", 0.4, "--gap", 0.035, "--tokens", 30)
        (self.folder / "config.toml").write_text(CONFIG)
        self.start("gateway", self.script, self.folder / "config.toml", "--port", GATEWAY, limit_files=self.log_limit)

    log_limit = None

    async def damage(self): ...
    async def repair(self): ...
    def remark(self): return ""

    async def fake(self, port, **settings):
        await self.client.post(f"http://127.0.0.1:{port}/fake", json=settings)

    async def request(self, second):
        started, first, done = time.monotonic(), None, False
        body = {"model": "main", "stream": True, "messages": [{"role": "user", "content": "Hello"}]}
        try:
            async with self.client.stream("POST", f"http://127.0.0.1:{GATEWAY}/v1/chat/completions", json=body) as reply:
                if reply.status_code == 503:
                    waited = time.monotonic() - started  # a quick no is fine, a no after a long wait is not
                    return self.results.append((second, "shed" if waited <= 1.5 else "bad", waited))
                async for line in reply.aiter_lines():
                    if line.startswith("data: ") and first is None:
                        first = time.monotonic() - started
                    done = done or line == "data: [DONE]"
        except httpx.HTTPError:
            pass
        good = done and first is not None and first <= 1.5
        self.results.append((second, "good" if good else "bad", first if good else time.monotonic() - started))

    async def run(self):
        self.start_all()
        try:
            async with httpx.AsyncClient(headers={"Authorization": "Bearer sk-drill"}, timeout=20, limits=httpx.Limits(max_connections=None)) as self.client:
                for _ in range(50):  # wait until the gateway sees both servers
                    with contextlib.suppress(httpx.HTTPError):
                        if len((await self.client.get(f"http://127.0.0.1:{GATEWAY}/ready")).json()["healthy"]) == 2:
                            break
                    await asyncio.sleep(0.2)
                await asyncio.sleep(1)
                start, tasks = time.monotonic(), []
                plan = {BREAK: self.damage, REPAIR: self.repair}
                while (second := time.monotonic() - start) < END:
                    if int(second) in plan:
                        await plan.pop(int(second))()
                    tasks.append(asyncio.create_task(self.request(int(second))))
                    await asyncio.sleep(1 / self.rate)
                await asyncio.gather(*tasks)
        finally:
            for process in self.processes.values():
                process.kill()
                process.wait()

    def report(self):
        count = collections.Counter(kind for _, kind, _ in self.results)
        line = "".join("X" if any(s == second and k == "bad" for s, k, _ in self.results) else
                       "s" if any(s == second and k == "shed" for s, k, _ in self.results) else "." for second in range(END))
        longest = max(seconds for _, _, seconds in self.results)
        print(f"{type(self).__name__.lower():<9} {line}  good {count['good'] / len(self.results):4.0%}  shed {count['shed']:3}  bad {count['bad']:3}"
              f"  longest wait {longest:4.1f} s  {self.remark()}", flush=True)


class Normal(Drill): ...


class Kill(Drill):
    """The server process dies."""
    async def damage(self): self.processes["mac"].kill()
    async def repair(self):
        self.processes["mac"].wait()
        self.start_mac()


class Hang(Drill):
    """The server accepts requests and never answers. Its health check is still fine."""
    async def damage(self): await self.fake(MAC, mode="hang")
    async def repair(self): await self.fake(MAC, mode="ok")


class Stall(Drill):
    """Answers begin and then stop in the middle."""
    async def damage(self): await self.fake(MAC, mode="stall")
    async def repair(self): await self.fake(MAC, mode="ok")


class Overload(Drill):
    """Five times as many users."""
    async def damage(self): self.rate = 15
    async def repair(self): self.rate = 3


class Slow(Drill):
    """Four clients open an answer and do not read it."""
    async def damage(self):
        async def lazy():
            body = {"model": "main", "stream": True, "messages": [{"role": "user", "content": "Hello"}]}
            async with self.client.stream("POST", f"http://127.0.0.1:{GATEWAY}/v1/chat/completions", json=body):
                await asyncio.sleep(REPAIR - BREAK)
        self.lazy = [asyncio.create_task(lazy()) for _ in range(4)]


class Disk(Drill):
    """The log file cannot grow any more, as on a full disk."""
    log_limit = 6000
    def remark(self):
        lines = (self.folder / "gateway.log").read_bytes().count(b'"id"')
        return f"{lines} of {len(self.results)} requests are in the log"


DRILLS = {d.__name__.lower(): d for d in (Normal, Kill, Hang, Stall, Overload, Slow, Disk)}

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("drill", choices=[*DRILLS, "all"])
    parser.add_argument("--guarded", action="store_true")
    a = parser.parse_args()
    script = here / "guarded_gateway.py" if a.guarded else here.parent / "45-gateway" / part / "gateway.py"
    for name in DRILLS if a.drill == "all" else [a.drill]:
        with tempfile.TemporaryDirectory() as folder:
            drill = DRILLS[name](Path(folder), script)
            asyncio.run(drill.run())
            drill.report()
