"""Milestone 6: a fair comparison."""
import json

import pytest
from agent_team import evaluate as evaluation
from agent_team.budget import Trace
from agent_team.evaluate import answer_of, evaluate, is_right, majority, report, same_tokens, sign_test, summary

TASKS = [{"id": "t1", "question": "How much?", "answer": "42"}]


def test_answer_of():
    assert answer_of("Text\n\n**ANSWER:** `Mail`, billing.") == "billing, mail"
    assert answer_of("ANSWER: 1\nmore\nANSWER: 2") == "2"
    assert answer_of("no answer") is None and answer_of("ANSWER:") is None and answer_of("") is None


def test_is_right():
    assert is_right("a, b", {"answer": "B, a"}) and is_right("one", {"answer": ["1", "one"]})
    assert not is_right("a", {"answer": "a, b"}) and not is_right(None, {"answer": "unknown"})


def test_majority_and_budget():
    assert majority(["b", None, "a", "a"]) == "a" and majority(["b", "a"]) == "b" and majority([None]) is None
    runs = [{"answer": "b", "tokens": 10}, {"answer": "a", "tokens": 10}, {"answer": "a", "tokens": 10}]
    assert same_tokens(runs, 30) == ("a", 30) and same_tokens(runs, 29) == ("b", 20)
    assert same_tokens(runs, 1) == ("b", 10), "the first attempt always counts"


def test_sign_test():
    assert sign_test(0, 0) == 1 and sign_test(3, 3) == 1
    assert sign_test(6, 0) == pytest.approx(0.03125)


def test_summary():
    row = lambda system, attempt, answer, tokens: {"task": "t1", "run": 1, "system": system, "attempt": attempt, "answer": answer, "tokens": tokens, "seconds": 1}
    rows = [row("team", 1, "42", 300), row("single", 1, "7", 100), row("single", 2, "42", 100), row("single", 3, "42", 100), {**row("team", 1, "42", 5), "run": 2}]
    got = summary(rows, TASKS)
    assert {name: dict(s["right"]) for name, s in got.items()} == {"team": {"t1": [True]}, "single agent, once": {"t1": [False]}, "single agent, same tokens": {"t1": [True]}}
    assert got["single agent, same tokens"]["tokens"] == [300]


def test_equal_tokens_and_continue(config, fake, monkeypatch):
    monkeypatch.setattr(evaluation, "MAX_ATTEMPTS", 20)
    evaluate(config, TASKS, 2)
    rows = [r for r in Trace(config.runs / "eval.jsonl").rows() if r["kind"] == "result"]
    for run in (1, 2):
        team = next(r for r in rows if r["system"] == "team" and r["run"] == run)
        assert sum(r["tokens"] for r in rows if r["system"] == "single" and r["run"] == run) >= team["tokens"]
    count = len(fake.asked)
    evaluate(config, TASKS, 2)
    assert len(fake.asked) == count, "finished runs must not run again"
    text = report(config, TASKS)
    assert "| team | 2 of 2 |" in text and "not clear" in text


def test_single_agent_may_finish(config, fake):
    """A weak opponent makes the team look good. So the single agent gets a last call for its answer, like the team."""
    fake.says["single"] = lambda messages: "ANSWER: 42" if "not search" in messages[1]["content"] else [("search_text", {"words": f"tea {len(messages)}"})]
    config.tokens = 1000
    evaluate(config, TASKS, 1)
    single = [r for r in Trace(config.runs / "eval.jsonl").rows() if r["system"] == "single"]
    assert single[0]["answer"] == "42" and "It likes tea" in fake.prompts["single"][-1][1]["content"]


def test_a_new_document_is_a_new_experiment(config, fake):
    evaluate(config, TASKS, 1)
    (config.docs / "a.md").write_text("changed")
    assert "No results" in report(config, TASKS)


def test_task_file(config):
    from pathlib import Path
    lines = (Path(__file__).parent.parent / "tasks" / "questions.jsonl").read_text().splitlines()
    tasks = [json.loads(line) for line in lines if line.strip()]
    assert len({t["id"] for t in tasks}) == len(tasks) and all(t["question"] and t["answer"] for t in tasks)
