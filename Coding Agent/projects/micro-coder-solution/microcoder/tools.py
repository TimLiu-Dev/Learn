"""Milestones 1 to 3: what the agent can do in a workspace."""

import fnmatch
import os
import re
import signal
import subprocess
import sys
import tempfile
import time
from dataclasses import dataclass, field
from pathlib import Path

SKIP = {".git", ".venv", "__pycache__", ".pytest_cache", "node_modules", "build"}
SECRET = [".env", ".env.*", "*.pem", "*.key", "*.jks", "*.keystore", "local.properties", "id_rsa*", "id_ed25519*"]


class ToolError(Exception):
    """A mistake that the model can correct. The text goes back to the model."""


def is_secret(file_name: str) -> bool:
    return any(fnmatch.fnmatchcase(file_name.lower(), pattern) for pattern in SECRET)


@dataclass
class Workspace:
    root: Path
    seen: dict[str, str] = field(default_factory=dict)  # path -> text at the last read, for edit_file

    def __post_init__(self):
        self.root = Path(self.root).resolve()

    def path(self, name: str) -> Path:
        """The real path of a file in the workspace. Raise ToolError for everything outside.

        "../secret", "/etc/passwd" and a symbolic link that leads outside must fail.
        Do not compare with startswith: "/work-evil" starts with "/work". Use resolve(), which follows ".." and links,
        and then is_relative_to(self.root), which compares folders (lesson 0033).
        """
        # >>> your part: Workspace.path
        path = (self.root / name).resolve()
        if not path.is_relative_to(self.root):
            raise ToolError(f"{name} is outside the workspace. Use a relative path such as src/app.py.")
        return path
        # <<< end

    def files(self) -> list[str]:
        """All files, without generated folders and without files that can contain secrets. list_files and search use it."""
        found = []
        for folder, folders, names in os.walk(self.root):
            folders[:] = sorted(f for f in folders if f not in SKIP)
            found += [str((Path(folder) / n).relative_to(self.root)) for n in sorted(names) if not is_secret(n)]
        return found


def list_files(ws: Workspace) -> str:
    files = ws.files()
    more = f"\n... {len(files) - 300} more files" if len(files) > 300 else ""
    return "\n".join(files[:300]) + more


def read_file(ws: Workspace, path: str, start: int = 1, limit: int = 200) -> str:
    """Lines start to start+limit-1, each as "12: text". Line numbers start at 1.

    After the last line of the part, if the file has more: "... 340 more lines. Continue with start=201."
    A folder, a missing file, a file that is not UTF-8 text, or a start after the end: ToolError.
    An empty file gives "(empty file)". A start or limit below 1 counts as 1.
    Remember the whole text in ws.seen[path], with its line endings as they are: edit_file compares it with the file later.
    So use read_bytes().decode("utf-8"). read_text() would turn "\\r\\n" into "\\n".
    """
    # >>> your part: read_file
    file = ws.path(path)
    if not file.is_file():
        raise ToolError(f"There is no file {path}. Use list_files or search.")
    try:
        text = file.read_bytes().decode("utf-8")
    except UnicodeDecodeError:
        raise ToolError(f"{path} is not a text file.") from None
    lines = text.splitlines()
    ws.seen[path] = text
    if not lines:
        return "(empty file)"
    start, limit = max(start, 1), max(limit, 1)
    if start > len(lines):
        raise ToolError(f"{path} has only {len(lines)} lines.")
    part = lines[start - 1 : start - 1 + limit]
    shown = "\n".join(f"{number}: {line}" for number, line in enumerate(part, start))
    rest = len(lines) - (start - 1 + len(part))
    return shown + (f"\n... {rest} more lines. Continue with start={start + len(part)}." if rest else "")
    # <<< end


def search(ws: Workspace, pattern: str, limit: int = 50) -> str:
    """Find a regular expression in all text files. One line for each match: "src/app.py:12: text".

    Files in the order of ws.files(). Skip files that are not UTF-8. Cut the text of a long line after 200 characters.
    Open each file through ws.path(name), and skip it if that fails: a link in the project can lead outside.
    With more than limit matches, show limit of them and then: "... more matches. Use a more exact pattern."
    No match: "No matches." A pattern that is not valid: ToolError.
    """
    # >>> your part: search
    try:
        expression = re.compile(pattern)
    except re.error as error:
        raise ToolError(f"The pattern is not valid: {error}") from None
    found = []
    for name in ws.files():
        try:
            lines = ws.path(name).read_text(encoding="utf-8").splitlines()
        except (UnicodeDecodeError, OSError, ToolError):
            continue
        for number, line in enumerate(lines, 1):
            if expression.search(line):
                if len(found) == limit:
                    return "\n".join(found) + "\n... more matches. Use a more exact pattern."
                found.append(f"{name}:{number}: {line.strip()[:200]}")
    return "\n".join(found) or "No matches."
    # <<< end


def edit_file(ws: Workspace, path: str, old: str, new: str) -> str:
    """Replace one exact piece of text. Return a short message such as "Changed src/app.py."

    ToolError, and the file stays as it is, when:
    - old is empty, or old equals new
    - the file was not read before ("Read ... before you edit it."),
      or it changed on the disk since the last read ("... changed since you read it."). Compare with ws.seen
    - old is not in the file ("The old text is not in ...", and tell the model to read the file again)
    - old is in the file more than once ("... 2 times", and ask for more lines around it)
    - a .py file would no longer compile (give the line and the message). Leave out this rule for a file that was broken before.
    same_endings() and _syntax_error() below help you. Read and write bytes, so that Python does not change line endings.
    Write a temporary file next to the target and use os.replace, so that a crash cannot leave half a file:
    tempfile.NamedTemporaryFile("wb", dir=<folder of the file>, delete=False). It has its own permissions, so copy those of the
    file with os.chmod(temporary.name, file.stat().st_mode). At the end, update ws.seen.
    """
    # >>> your part: edit_file
    file = ws.path(path)
    if not old or old == new:
        raise ToolError("old must not be empty, and new must be different.")
    if path not in ws.seen:
        raise ToolError(f"Read {path} before you edit it.")
    text = file.read_bytes().decode("utf-8") if file.is_file() else None
    if text != ws.seen[path]:
        raise ToolError(f"{path} changed since you read it. Read it again.")
    old, new = same_endings(text, old), same_endings(text, new)
    count = text.count(old)
    if count == 0:
        raise ToolError(f"The old text is not in {path}. Read the file again and copy the text exactly, without line numbers.")
    if count > 1:
        raise ToolError(f"The old text is in {path} {count} times. Add more lines around it.")
    changed = text.replace(old, new)
    if path.endswith(".py") and _syntax_error(text) is None and (problem := _syntax_error(changed)):
        raise ToolError(f"This edit would break {path}: {problem}. Nothing was changed.")
    with tempfile.NamedTemporaryFile("wb", dir=file.parent, delete=False) as temporary:
        temporary.write(changed.encode("utf-8"))
    os.chmod(temporary.name, file.stat().st_mode)
    os.replace(temporary.name, file)
    ws.seen[path] = changed
    return f"Changed {path}."
    # <<< end


def same_endings(file_text: str, text: str) -> str:
    """The text with the line endings of the file. A model usually writes "\\n", also for a Windows file."""
    return text.replace("\r\n", "\n").replace("\n", "\r\n") if "\r\n" in file_text else text


def _syntax_error(text: str) -> str | None:
    try:
        compile(text, "file", "exec", dont_inherit=True)
    except (SyntaxError, ValueError) as error:
        return f"line {getattr(error, 'lineno', '?')}: {error}"
    return None


def create_file(ws: Workspace, path: str, text: str) -> str:
    file = ws.path(path)
    if file.exists():
        raise ToolError(f"{path} exists. Use edit_file.")
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(text, encoding="utf-8")
    ws.seen[path] = text
    return f"Created {path}."


@dataclass
class RunResult:
    status: str  # "ok", "failed" or "timeout"
    output: str


def shorten(text: str, limit: int = 6000) -> str:
    """Keep the start and the end of a long text. The middle is the least useful part of a test log.

    With more than limit characters: limit // 4 characters from the start, a line "... 1234 characters left out ...",
    and the rest of the limit from the end.
    """
    # >>> your part: shorten
    if len(text) <= limit:
        return text
    head = limit // 4
    tail = limit - head
    return f"{text[:head]}\n... {len(text) - limit} characters left out ...\n{text[-tail:]}"
    # <<< end


def run_command(ws: Workspace, argv: list[str], seconds: float = 60) -> RunResult:
    """Run a program in the workspace, without a shell. The output has stdout and stderr together, shortened.

    - Environment: only PATH, HOME=<workspace>, LANG=C.UTF-8 and PYTHONDONTWRITEBYTECODE=1. Your keys must not be in it.
    - No input: the program must not wait for a keyboard.
    - After `seconds`: stop the program and every program that it started, and return "timeout" with the output so far.
      start_new_session=True gives them one group, and os.killpg stops the group.
    - Stop the group after a normal end too. A program in the background may still run.
    - Write the output to a file, not to a pipe: tempfile.TemporaryFile(). A program that runs on in the background
      can hold a pipe open, and then you would wait for it.
    - A program that does not exist or cannot be started (OSError): ToolError.
    """
    # >>> your part: run_command
    environment = {"PATH": os.environ.get("PATH", ""), "HOME": str(ws.root), "LANG": "C.UTF-8", "PYTHONDONTWRITEBYTECODE": "1"}
    with tempfile.TemporaryFile() as output:
        try:
            process = subprocess.Popen(argv, cwd=ws.root, env=environment, stdin=subprocess.DEVNULL, stdout=output, stderr=subprocess.STDOUT, start_new_session=True)
        except OSError as error:
            raise ToolError(f"Cannot start {argv[0]}: {error.strerror}.") from None
        try:
            status = "ok" if process.wait(seconds) == 0 else "failed"
        except subprocess.TimeoutExpired:
            status = "timeout"
        try:
            os.killpg(process.pid, signal.SIGKILL)  # also after a normal end: background programs may still run
        except (ProcessLookupError, PermissionError):
            pass
        process.wait()
        output.seek(0)
        return RunResult(status, shorten(output.read().decode("utf-8", "replace")))
    # <<< end


# macOS can take away rights from a program: no network, and no writing outside the workspace.
# Apple calls sandbox-exec deprecated, but it still works and needs no installation. On Linux, use a container.
PROFILE = """(version 1)(allow default)(deny network*)(deny file-write*)
(allow file-write* (subpath (param "ROOT")) (literal "/dev/null"))
(deny file-read* (subpath (param "HOME_SSH")) (subpath (param "HOME_AWS")) (subpath (param "HOME_OMLX")))"""


def sandboxed(ws: Workspace, argv: list[str]) -> list[str]:
    if sys.platform != "darwin":
        return argv
    home = Path.home()
    return ["/usr/bin/sandbox-exec", "-D", f"ROOT={ws.root}", "-D", f"HOME_SSH={home / '.ssh'}", "-D", f"HOME_AWS={home / '.aws'}", "-D", f"HOME_OMLX={home / '.omlx'}", "-p", PROFILE, *argv]


def run_tests(ws: Workspace, seconds: float = 60) -> RunResult:
    start = time.monotonic()
    argv = [sys.executable, "-m", "pytest", "-q", "--tb=short", "--no-header", "-p", "no:cacheprovider"]
    result = run_command(ws, sandboxed(ws, argv), seconds)
    result.output += f"\n[tests {result.status} after {time.monotonic() - start:.1f} s]"
    return result
