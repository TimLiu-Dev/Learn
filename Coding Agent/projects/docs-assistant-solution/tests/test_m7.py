import re
from pathlib import Path

from release_check import decide

OLD = {"a": True, "b": True, "c": False, "d": True}


def test_better_or_equal_is_allowed():
    assert decide(OLD, OLD | {"c": True}, {"a"}) == []


def test_one_loss_is_tolerated_and_two_are_not():
    assert decide(OLD, OLD | {"a": False}, set()) == []
    assert decide(OLD, OLD | {"d": False, "a": False, "c": True}, set()) == ["2 questions got worse: a, d"]


def test_must_pass_has_no_tolerance():
    assert decide(OLD, OLD | {"a": False}, {"a"}) == ["must pass: a"]


def test_missing_questions_are_reported():
    assert decide(OLD, {"a": True, "b": True, "c": True}, set()) == ["missing: d"]


def test_missing_is_not_also_worse():
    assert decide(OLD, {}, set()) == ["missing: a", "missing: b", "missing: c", "missing: d"]


def test_dockerfile():
    """This reads the file only. "docker build" is the real test."""
    text = (Path(__file__).resolve().parents[1] / "Dockerfile").read_text()
    lines = [line for line in text.splitlines() if line and not line.startswith("#")]
    first = {word: next((i for i, line in enumerate(lines) if re.search(word, line)), None) for word in (r"^COPY.*requirements\.txt", r"^RUN pip install", r"^RUN python.*TextEmbedding", r"^COPY.*assistant", r"^COPY.*docs", r"^COPY.*static", r"^USER app")}
    assert None not in first.values(), f"missing: {[w for w, i in first.items() if i is None]}"
    order = list(first.values())
    assert order[0] < order[1] < order[2] < order[3] < order[6] and order[2] < min(order[4], order[5]) and max(order[4], order[5]) < order[6]
    assert not any(re.search(r"\.env|COPY \. ", line) for line in lines)


def test_a_must_pass_question_that_was_not_asked():
    assert decide({}, {}, {"x"}) == ["must pass: x"]
