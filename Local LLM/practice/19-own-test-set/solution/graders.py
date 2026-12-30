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
    found = re.findall(r"-?\d[\d,]*(?:\.\d+)?", text)
    return float(found[-1].replace(",", "")) if found else None


def code_block(text):
    """The last fenced code block, or the whole text if there is none."""
    blocks = re.findall(r"```[\w+-]*\n(.*?)```", text, flags=re.S)
    return blocks[-1] if blocks else text


def check_json(text, fields):
    try:
        data = json.loads(code_block(text))
    except ValueError as error:
        return f"no valid JSON: {error}"
    if not isinstance(data, dict):
        return f"JSON is a {type(data).__name__}, not an object"
    wrong = {key: data.get(key) for key, value in fields.items() if key not in data or data[key] != value}
    return f"wrong fields: {wrong}" if wrong else None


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
    text = clean(answer)
    if not text:
        return False, ["empty answer"]
    if not run_code and any(check["type"] == "python" for check in checks):
        return None, ["skipped: needs --run-code"]
    reasons = [reason for check in checks if (reason := problem(text, check))]
    return not reasons, reasons
