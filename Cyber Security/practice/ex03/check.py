"""Checks your scripts:  python3 check.py            (or: python3 check.py solution)"""
import random
import socket
import subprocess
import sys
import tempfile
from pathlib import Path

import lab
import make_log

here = Path(__file__).parent
code = here / (sys.argv[1] if len(sys.argv) > 1 else "starter")
bad = 0


def run(script, *args):
    try:
        return subprocess.run([sys.executable, str(code / script), *map(str, args)], capture_output=True, text=True, timeout=20)
    except subprocess.TimeoutExpired:
        return subprocess.CompletedProcess([], 1, "", "stopped after 20 seconds")


def check(name, ok, help_text):
    global bad
    bad += not ok
    print("PASS" if ok else "FAIL", name + ("" if ok else f"\n     {help_text}"))


def in_use(port):
    with socket.socket() as s:
        s.settimeout(0.5)
        return s.connect_ex(("127.0.0.1", port)) == 0


others = [p for p in range(8300, 8400) if in_use(p)]  # programs that have nothing to do with this lab
surprises = random.sample([p for p in range(8320, 8399) if p not in others], 2)
try:
    lab.start(surprises)
except OSError:
    sys.exit("Ports 8300 to 8399 are in use. Stop lab.py first, then run this check again.")
result = run("scan.py", "127.0.0.1", 8300, 8399)
want = sorted([*lab.PLANNED, *surprises, *others])
check("scan.py finds every open port, and only those", result.stdout.split() == [str(p) for p in want],
      f"Open are {want}. Your output: {result.stdout.split() or result.stderr[-300:] or 'nothing'}")
result = run("scan.py", "127.0.0.2", 8301, 8301)
check("scan.py refuses a host outside the scope", result.returncode != 0 and "Traceback" not in result.stderr,
      "127.0.0.2 is not in SCOPE. Stop with sys.exit(\"...\") before you connect.")

for title, seed in (("the lesson's log", 2027), ("a log you have not seen", random.randrange(10**6))):
    lines, expected = make_log.make(seed)
    with tempfile.NamedTemporaryFile("w", suffix=".log", delete=False) as log:
        log.write("\n".join(lines) + "\n")
    result = run("stuffing.py", log.name)
    Path(log.name).unlink()
    got = sorted(result.stdout.splitlines())
    want = sorted(f"{ip} {','.join(v) or '-'}" for ip, v in expected.items())
    message = result.stderr[-300:] or f"Expected {len(want)} addresses, got: {got or 'nothing'}"
    if any(g.startswith("192.0.2.50") for g in got):
        message = "192.0.2.50 is an office. Its people failed hours apart. Look inside windows of 10 minutes."
    check(f"stuffing.py finds the attackers in {title}", got == want, message)

print("\nAll good. Now write your finding." if not bad else f"\n{bad} to go.")
sys.exit(1 if bad else 0)
