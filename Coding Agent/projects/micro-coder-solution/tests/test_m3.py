import sys
import time

import pytest

from microcoder.tools import ToolError, run_command, run_tests, shorten


def python(code):
    return [sys.executable, "-c", code]


def test_status_and_output(ws):
    result = run_command(ws, python("import sys; print('out'); print('err', file=sys.stderr)"))
    assert result.status == "ok" and "out" in result.output and "err" in result.output
    assert run_command(ws, python("raise SystemExit(3)")).status == "failed"
    with pytest.raises(ToolError):
        run_command(ws, ["no-such-program"])


def test_no_secrets_and_no_input(ws, monkeypatch):
    monkeypatch.setenv("COURSE_API_KEY", "secret-key")
    monkeypatch.setenv("DATABASE_LOGIN", "secret-login")
    result = run_command(ws, python("import os, sys; print(sorted(os.environ)); print(repr(sys.stdin.read()))"), seconds=5)
    assert "COURSE_API_KEY" not in result.output and "DATABASE_LOGIN" not in result.output and "''" in result.output


def test_timeout_stops_the_children_too(ws):
    code = "import subprocess, sys, time; subprocess.Popen([sys.executable, '-c', \"import time; time.sleep(1.5); open('alive', 'w')\"]); print('started', flush=True); time.sleep(30)"
    start = time.monotonic()
    result = run_command(ws, python(code), seconds=1)
    assert result.status == "timeout" and "started" in result.output and time.monotonic() - start < 4
    time.sleep(1.2)
    assert not (ws.root / "alive").exists()


def test_background_program_does_not_block(ws):
    start = time.monotonic()
    result = run_command(ws, python("import subprocess; subprocess.Popen(['sleep', '20'])"), seconds=10)
    assert result.status == "ok" and time.monotonic() - start < 5


def test_background_program_is_stopped_after_a_normal_end(ws):
    run_command(ws, python("import subprocess, sys; subprocess.Popen([sys.executable, '-c', \"import time; time.sleep(1); open('alive', 'w')\"])"))
    time.sleep(1.5)
    assert not (ws.root / "alive").exists()


def test_a_file_that_is_no_program(ws):
    with pytest.raises(ToolError):
        run_command(ws, ["./calc.py"])


def test_shorten():
    assert shorten("short", 100) == "short"
    text = "START" + "x" * 10_000 + "END"
    result = shorten(text, 1000)
    assert result.startswith("START") and result.endswith("END") and "9008 characters left out" in result and len(result) < 1060


def test_run_tests(ws):
    result = run_tests(ws)
    assert result.status == "failed" and "test_add" in result.output
    (ws.root / "calc.py").write_text("def add(a, b):\n    return a + b\n")
    assert run_tests(ws).status == "ok"


@pytest.mark.skipif(sys.platform != "darwin", reason="the sandbox of this project is for macOS")
def test_sandbox(ws):
    outside = ws.root.parent / "work-evil" / "new.txt"
    (ws.root / "tests" / "test_calc.py").write_text(f"""
import socket
import pytest

def test_cannot_write_outside():
    with pytest.raises(PermissionError):
        open({str(outside)!r}, "w")

def test_has_no_network():
    with pytest.raises(PermissionError):
        socket.create_connection(("127.0.0.1", 9), timeout=2)
""")
    result = run_tests(ws)
    assert result.status == "ok", result.output
