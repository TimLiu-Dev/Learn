"""Your test cases from Lesson 19, asked and graded."""
import json
from pathlib import Path

from .client import ask
from .graders import grade
from .store import key_of


def load_cases(path):
    lines = Path(path).read_text(encoding="utf-8").splitlines()
    cases = [json.loads(line) for line in lines if line.strip()]
    ids = [case["id"] for case in cases]
    if len(set(ids)) < len(ids):
        raise ValueError(f"{path}: some case ids are used twice")
    return cases


def version(cases):
    """Changes if a prompt or a check changes. The order does not matter. (Not the same text as in Lesson 19.)"""
    return key_of(sorted([case["id"], case["prompt"], case["checks"]] for case in cases))[:10]


def run_case(target, case, run_code=False, timeout=600):
    answer = ask(target, case["prompt"], case.get("max_tokens", 1500), timeout)
    passed, reasons = grade(answer.text, case["checks"], run_code)
    if answer.finish == "length":
        reasons = ["stopped at max_tokens", *reasons]
    return {"passed": passed, "reasons": reasons, "answer": answer.text, "finish": answer.finish,
            "written": answer.written, "seconds": round(answer.seconds, 2)}
