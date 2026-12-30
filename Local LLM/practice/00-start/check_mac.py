"""What is on this Mac, and which lesson needs it? This program only reads. It installs and changes nothing.

    python3.11 practice/00-start/check_mac.py
"""
import json
import os
import platform
import shutil
import subprocess
import sys
import urllib.error
import urllib.request

TOOLS = [  # command, how to ask for the version, first lesson, how to get it
    ("python3.11", "--version", "1", "brew install python@3.11"),
    ("git", "--version", "22", "xcode-select --install"),
    ("omlx", "--version", "1", "Lesson 3 compares the runtimes"),
    ("node", "--version", "39", "brew install node@24"),
    ("docker", "--version", "48", "Docker Desktop, or: brew install colima docker"),
    ("kubectl", "version --client", "49", "brew install kubectl kind"),
]


def version(command, question):
    try:
        done = subprocess.run([command, *question.split()], capture_output=True, text=True, timeout=20)
    except (OSError, subprocess.TimeoutExpired):
        return "is there, but gives no answer"
    text = (done.stdout or done.stderr).strip()
    return text.splitlines()[0] if text else "is there"


def server(base="http://localhost:8000/v1"):
    try:
        headers = {"Authorization": f"Bearer {os.environ['LLM_KEY']}"} if os.environ.get("LLM_KEY") else {}
        with urllib.request.urlopen(urllib.request.Request(base + "/models", headers=headers), timeout=5) as response:
            return f"answers, {len(json.load(response)['data'])} models"
    except urllib.error.HTTPError as error:
        return f"answers with status {error.code}" + (": it wants the right key in LLM_KEY" if error.code == 401 else "")
    except (OSError, ValueError, KeyError):
        return "no answer. Start it with: omlx start"


if __name__ == "__main__":
    print(f"This program runs with Python {platform.python_version()}: {sys.executable}\n")
    for command, question, lesson, how in TOOLS:
        found = shutil.which(command)
        print(f"{'ok ' if found else '-- '} {command:11}{version(command, question) if found else f'missing. You need it in Lesson {lesson}: {how}'}")
    print(f"\nModel server on port 8000: {server()}")
    print(f"Free disk space: {shutil.disk_usage('/').free / 1e9:.0f} GB")
