#!/usr/bin/env python3
"""Check who can use your model server. It only reads and asks; it changes nothing and never prints a key.

    python3.11 check_access.py                 oMLX on port 8000
    python3.11 check_access.py --port 8080     another server on this machine, for example Open WebUI
"""
import argparse
import json
import pathlib
import shutil
import socket
import subprocess
import urllib.error
import urllib.request

problems = 0


def report(ok, text, repair=""):
    global problems
    problems += not ok
    print(("ok       " if ok else "PROBLEM  ") + text + ("" if ok or not repair else f"\n           Repair: {repair}"))


def status(url, headers=None):
    """The HTTP status code, or None if nobody answers."""
    try:
        return urllib.request.urlopen(urllib.request.Request(url, headers=headers or {}), timeout=10).status
    except urllib.error.HTTPError as error:
        return error.code
    except OSError:
        return None


def own_address():
    """This machine's address in the local network. connect() on a UDP socket sends nothing."""
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
        try:
            s.connect(("192.0.2.1", 9))
            return s.getsockname()[0]
        except OSError:
            return None


def tailscale(*command):
    if not shutil.which("tailscale"):
        return {}
    done = subprocess.run(["tailscale", *command, "--json"], capture_output=True, text=True, timeout=20)
    try:
        return json.loads(done.stdout)
    except ValueError:
        return {}


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--port", type=int, default=8000)
    port = parser.parse_args().port

    settings = pathlib.Path("~/.omlx/settings.json").expanduser()
    if port == 8000 and settings.exists():
        config = json.loads(settings.read_text())
        server, auth = config.get("server", {}), config.get("auth", {})
        report(server.get("host") in ("127.0.0.1", "localhost", "::1"), f"oMLX listens on {server.get('host')}", "host = Localhost only")
        report(not auth.get("skip_api_key_verification"), "oMLX asks for its key", "switch off 'Disable all authentication'")
        if "*" in server.get("cors_origins", []):
            print("note     Every web page may call oMLX (CORS *). This is acceptable only while the key is on.")

    paths = ["/v1/models", "/api/models"]  # the second one is Open WebUI
    codes = {path: status(f"http://127.0.0.1:{port}{path}") for path in paths}
    if codes[paths[0]] is None:
        print(f"note     Nobody answers on port {port}. Start the server and run this again.")
    else:
        open_paths = [path for path in paths if codes[path] == 200 and is_json(f"http://127.0.0.1:{port}{path}")]
        report(not open_paths, f"without a key: {codes}", "switch on the key or the login")

    address = own_address()
    if address:
        with socket.socket() as s:
            s.settimeout(3)
            is_open = s.connect_ex((address, port)) == 0
        report(not is_open, f"port {port} is {'open' if is_open else 'closed'} for the local network", "let the server listen on 127.0.0.1 only")

    shared = tailscale("serve", "status")
    public = [name for name, on in (shared.get("AllowFunnel") or {}).items() if on]
    report(not public, "Tailscale Funnel is off" if not public else "Tailscale Funnel: public on the internet", "tailscale funnel reset")
    for name, web in (shared.get("Web") or {}).items():
        for path, handler in web.get("Handlers", {}).items():
            print(f"note     Tailscale shares {path} -> {handler.get('Proxy', 'files')} with your private network")

    print(f"\n{problems} problem(s)")


def is_json(url):
    """Open WebUI answers unknown paths with its web page. That is no open API."""
    with urllib.request.urlopen(url, timeout=10) as response:
        return "json" in response.headers.get("Content-Type", "")


if __name__ == "__main__":
    main()
