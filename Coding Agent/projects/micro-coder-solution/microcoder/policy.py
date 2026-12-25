"""Milestone 4: the program decides what is allowed, not the model."""

import fnmatch
from dataclasses import dataclass

from .tools import is_secret

READ_ONLY = {"list_files", "read_file", "search"}


@dataclass(frozen=True)
class Policy:
    ask_before_edit: bool = False
    protected: tuple[str, ...] = ("tests/*", "test_*.py", "*/test_*.py", "conftest.py", "*/conftest.py", "pytest*", "pyproject.toml", "setup.cfg", "tox.ini", ".github/*")


def decide(policy: Policy, tool: str, arguments: dict) -> tuple[str, str]:
    """Return ("allow" | "ask" | "deny", reason). The first rule that matches wins.

    1. An absolute path, or a path whose ".." leave the project: deny, with the word "outside" in the reason.
       "../project/tests/a.py" can lead back to a protected file, and rule 4 would not see it.
    2. A path whose file name is_secret(): deny, for reading too.
    3. A tool of READ_ONLY, and run_tests: allow.
    4. edit_file or create_file on a path that matches policy.protected: deny.
       An agent that may change the tests, or the settings of pytest, can make every test pass.
    5. edit_file or create_file: "ask" if policy.ask_before_edit, else allow.
    6. Everything else, so also a tool that somebody adds later: deny.

    Compare in lower case, because the file system of a Mac ignores case. Clean the path first:
    "./tests/a.py", "src/../tests/a.py" and "tests//a.py" are all the protected file tests/a.py.
    """
    # >>> your part: decide
    parts: list[str] = []
    asked = str(arguments.get("path", "")).lower()
    for part in asked.split("/"):
        if asked.startswith("/") or (part == ".." and not parts):
            return "deny", "This path leads outside the project. Use a relative path such as src/app.py."
        if part == "..":
            parts.pop()
        elif part not in ("", "."):
            parts.append(part)
    path = "/".join(parts)
    if parts and is_secret(parts[-1]):
        return "deny", "This file can contain secrets."
    if tool in READ_ONLY or tool == "run_tests":
        return "allow", ""
    if tool in ("edit_file", "create_file"):
        if any(fnmatch.fnmatchcase(path, pattern.lower()) for pattern in policy.protected):
            return "deny", "Tests and CI files are protected. Change the code, not the test."
        return ("ask", "Edits need approval.") if policy.ask_before_edit else ("allow", "")
    return "deny", f"The tool {tool} is not allowed."
    # <<< end
