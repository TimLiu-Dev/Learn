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
    """10 characters that change if an id, a prompt or a check changes. The order of the cases does not matter. (Lesson 19. The text itself may differ from there.)
    """
    raise NotImplementedError("version")


def run_case(target, case, run_code=False, timeout=600):
    """Ask the prompt of the case (max_tokens from the case, or 1500), then grade the answer.

    Return: passed, reasons, answer, finish, written, seconds.
    If the answer stopped with the finish reason "length", put "stopped at max_tokens" in front of the reasons.
    """
    raise NotImplementedError("run_case")
