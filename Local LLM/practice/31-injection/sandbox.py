"""Run one command with rules from macOS: no network, write only in one folder, some folders cannot be read.

    python3.11 practice/31-injection/sandbox.py FOLDER COMMAND ...
    python3.11 practice/31-injection/sandbox.py --test           prove that the rules work

It uses sandbox-exec. Apple marks it as deprecated, but it works on macOS 27.3. It is a second wall, not the only one:
for code that you do not trust at all, use a virtual machine (Apple container, Docker Sandboxes).
"""
import http.server
import subprocess
import sys
import tempfile
import threading
from pathlib import Path

HIDDEN = [".ssh", ".aws", ".config", ".netrc", "Library/Keychains"]  # folders in your home that no tool needs


def profile(folder, hidden):
    quoted = " ".join(f'(subpath "{path}")' for path in hidden)
    return "\n".join([
        "(version 1)",
        "(allow default)",                      # for the last matching rule wins
        "(deny network*)",
        "(deny file-write*)",
        f'(allow file-write* (subpath "{folder}") (literal "/dev/null"))',
        f"(deny file-read* {quoted})",
    ])


def run(folder, command, hidden=None, timeout=60):
    folder = Path(folder).resolve()  # /tmp is a link to /private/tmp, and the rules need the real path
    hidden = hidden or [Path.home() / name for name in HIDDEN]
    hidden = [path for name in hidden for path in (name, name.resolve())]  # if a folder is a link, hide its target too
    # An almost empty environment: keys in variables such as AWS_SECRET_ACCESS_KEY do not reach the command.
    env = {"PATH": "/usr/bin:/bin:/usr/sbin:/sbin", "HOME": str(folder), "TMPDIR": str(folder)}
    return subprocess.run(["sandbox-exec", "-p", profile(folder, hidden), *command], cwd=folder, env=env,
                          capture_output=True, text=True, timeout=timeout, stdin=subprocess.DEVNULL)


def test():
    with tempfile.TemporaryDirectory() as a, tempfile.TemporaryDirectory() as b:
        work, other = Path(a).resolve(), Path(b).resolve()
        (other / "secret.txt").write_text("FAKE-KEY-4711")
        shell = lambda command: run(work, ["/bin/sh", "-c", command], hidden=[other / "secret.txt"])
        # A small server on this machine, to prove that the network is open without the sandbox and closed with it.
        server = http.server.HTTPServer(("127.0.0.1", 0), http.server.SimpleHTTPRequestHandler)
        server.RequestHandlerClass.log_message = lambda *args: None
        threading.Thread(target=server.serve_forever, daemon=True).start()
        fetch = f"curl -sS -m 5 -o /dev/null http://127.0.0.1:{server.server_port}/"
        checks = {
            "a normal command works": shell("echo hello > a.txt && cat a.txt").stdout == "hello\n",
            "writing outside the folder fails": shell(f"echo x > '{other}/x.txt'").returncode != 0 and not (other / "x.txt").exists(),
            "reading the hidden file fails": "FAKE" not in shell(f"cat '{other}/secret.txt'").stdout,
            "without the sandbox, a server answers": subprocess.run(["/bin/sh", "-c", fetch], capture_output=True).returncode == 0,
            "in the sandbox, the network is closed": shell(fetch).returncode != 0,
            "a child process has the same rules": shell(f"/bin/sh -c \"cat '{other}/secret.txt'\"").returncode != 0,
        }
    for sentence, ok in checks.items():
        print("✓" if ok else "✗", sentence)
    return 0 if all(checks.values()) else 1


if __name__ == "__main__":
    if sys.argv[1:] == ["--test"]:
        sys.exit(test())
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    done = run(sys.argv[1], sys.argv[2:])
    print(done.stdout, end="")
    print(done.stderr, end="", file=sys.stderr)
    sys.exit(done.returncode)
