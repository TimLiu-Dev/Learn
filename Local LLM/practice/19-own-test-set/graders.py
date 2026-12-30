"""Automatic checks for one answer. A case passes only if every check passes.

    grade(answer, checks, run_code=False) -> (passed, reasons)

`passed` is True, False or None. None means "skipped": the case needs `run_code=True`.
"""
import json
import re
import subprocess
import sys
import tempfile


def clean(text):
    """Remove thinking that leaked into the answer, and spaces at both ends."""
    return re.sub(r"<think>.*?</think>", "", text, flags=re.S).strip()


def normal(text):
    """Small letters, single spaces, no full stop at the end."""
    return re.sub(r"\s+", " ", text).strip().lower().rstrip(".")


def last_number(text):
    """The last number in the text, or None. '1,250.50 EUR' gives 1250.5."""
    raise NotImplementedError("last_number")


def code_block(text):
    """The last fenced code block, or the whole text if there is none."""
    blocks = re.findall(r"```[\w+-]*\n(.*?)```", text, flags=re.S)
    return blocks[-1] if blocks else text


def check_json(text, fields):
    """None if the text is a JSON object in which every key of `fields` has the expected value.
    Otherwise a short reason. The JSON may be inside a code block. Extra keys are allowed."""
    raise NotImplementedError("check_json")


def check_python(text, tests, seconds=10):
    """Run the code of the model, then the tests. This is a separate process with a time limit, NOT a sandbox."""
    with tempfile.TemporaryDirectory() as folder:
        try:
            done = subprocess.run([sys.executable, "-I", "-c", code_block(text) + "\n\n" + tests],
                                  cwd=folder, capture_output=True, text=True, timeout=seconds)
        except subprocess.TimeoutExpired:
            return f"code ran longer than {seconds} s"
    return None if done.returncode == 0 else "code failed: " + (done.stderr.strip().splitlines() or ["no message"])[-1]


def problem(text, check):
    """None if this check passes, otherwise a short reason."""
    kind, value = check["type"], check.get("value")
    if kind == "exact":
        return None if normal(text) == normal(value) else f"expected exactly {value!r}"
    if kind == "contains":
        missing = [word for word in value if normal(word) not in normal(text)]
        return f"missing: {missing}" if missing else None
    if kind == "not_contains":
        found = [word for word in value if normal(word) in normal(text)]
        return f"must not contain: {found}" if found else None
    if kind == "regex":
        return None if re.search(value, text, flags=re.M) else f"no match for {value}"
    if kind == "max_words":
        count = len(text.split())
        return f"{count} words, at most {value} allowed" if count > value else None
    if kind == "number":
        got = last_number(text)
        near = got is not None and abs(got - value) <= check.get("tolerance", 0) + 1e-9
        return None if near else f"expected {value}, found {got}"
    if kind == "json":
        return check_json(text, value)
    if kind == "python":
        return check_python(text, value)
    raise ValueError(f"unknown check type: {kind}")


def grade(answer, checks, run_code=False):
    """1. Clean the answer. An empty answer fails with the reason "empty answer".
    2. If a check has the type "python" and run_code is False, return (None, ["skipped: needs --run-code"]).
    3. Collect the reasons of all checks that do not pass. No reasons means passed."""
    raise NotImplementedError("grade")
