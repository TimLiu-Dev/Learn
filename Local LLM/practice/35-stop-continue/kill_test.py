"""Kill the program with kill -9 at bad moments, and continue it in a new process. No model needed.

    .venv/bin/python kill_test.py            your release.py
    .venv/bin/python kill_test.py solution   the answer
"""
import os
import signal
import sqlite3
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
PROGRAM = HERE / ("solution/release.py" if "solution" in sys.argv else "release.py")
folder = tempfile.TemporaryDirectory()
ENV = {**os.environ, "RUN_FOLDER": folder.name, "PYTHONDONTWRITEBYTECODE": "1"}


def run(*arguments):
    done = subprocess.run([sys.executable, PROGRAM, *arguments, "--fake"], env=ENV, capture_output=True, text=True, timeout=60)
    return done.stdout + done.stderr


def run_and_kill(when, *arguments):
    """Start the program slowly. When a line begins with `when`, send signal 9. The program cannot react to it."""
    process = subprocess.Popen([sys.executable, PROGRAM, *arguments, "--fake", "--slow"], env=ENV, stdout=subprocess.PIPE, text=True)
    for line in process.stdout:
        if line.startswith(when):
            process.send_signal(signal.SIGKILL)
            break
    process.wait()
    return process.returncode == -signal.SIGKILL


def published(version):
    try:
        with sqlite3.connect(Path(folder.name, "published.sqlite")) as db:
            return db.execute("SELECT count(*) FROM releases WHERE version = ?", (version,)).fetchone()[0]
    except sqlite3.OperationalError:
        return 0


results = []


def check(sentence, ok, output=""):
    results.append(ok)
    print(f"{'✓' if ok else '✗'} {sentence}" + ("" if ok else "\n    " + output.strip().replace("\n", "\n    ")[-900:]))


killed = run_and_kill("draft", "start", "v1")
out = run("continue", "v1")
ran = [line.split(" (")[0] for line in out.splitlines() if "(process" in line and not line.startswith(" ")]
check("Killed inside `draft`: the new process starts with `draft` and does not run `collect` again", killed and ran == ["draft"], f"nodes that ran: {ran}\n{out}")
check("Then it waits for a person, and nothing is published", "WAITING" in out and published("v1") == 0, out)

killed = run_and_kill("publish", "answer", "v1", "yes")
check("Killed inside `publish`: the release is out, but the graph does not know it", killed and published("v1") == 1, f"killed: {killed}, published: {published('v1')} times")
out = run("continue", "v1")
check("After `continue` it is still published exactly once", published("v1") == 1 and "FINISHED" in out, f"published: {published('v1')} times\n{out}")

out = run("start", "v2") + run("answer", "v2", "no")
check("The answer “no” publishes nothing", published("v2") == 0 and "FINISHED" in out, f"published: {published('v2')} times\n{out}")
out = run("start", "v3") + run("answer", "v3", "shorter please")
check("A wish leads to a new draft and a new question", out.count("draft (process") == 2 and out.count("WAITING") == 2, out)

folder.cleanup()
print(f"{sum(results)} of {len(results)} checks pass")
sys.exit(not all(results))
