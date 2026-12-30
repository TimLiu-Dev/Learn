"""Tests for the team, with a fake model that follows simple rules. No server needed.

    python3.11 test_team.py            your team.py
    python3.11 test_team.py solution   the answer
"""
import json
import re
import sys
import threading
import time
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
sys.path[:0] = [str(HERE.parent), str(HERE.parent / "27-agent-loop"), str(HERE / "solution" if "solution" in sys.argv else HERE), str(HERE)]
from agent import Limits
from llm import Reply
from team import run_team

FILES = {f"{name}.txt": f"The secret of {name} is {number}." for number, name in enumerate(["ant", "bee", "cat", "dog"], 10)}
USAGE = {"prompt_tokens": 100, "completion_tokens": 10}


class FakeModel:
    """The lead plans with `plan`. A worker reads its files and reports the numbers. The last call repeats its prompt."""
    def __init__(self, plan, broken_worker=None):
        self.plan, self.broken, self.lock, self.now, self.most, self.prompts = plan, broken_worker, threading.Lock(), 0, 0, []

    def __call__(self, messages, tools=None, **options):
        text = " ".join(m.get("content") or "" for m in messages)
        with self.lock:
            self.prompts.append(text)
            self.now += 1
            self.most = max(self.most, self.now)
        time.sleep(0.1 if tools else 0)
        with self.lock:
            self.now -= 1
        if not tools:
            return Reply(text=self.plan if len(self.prompts) == 1 else "JOINED " + text, usage=USAGE, finish="stop")
        if self.broken and self.broken in text:
            return Reply(text="BLOCKED: I cannot read", usage=USAGE, finish="stop")
        if messages[-1]["role"] == "tool":
            return Reply(text="numbers: " + ", ".join(re.findall(r"is (\d+)", text)), usage=USAGE, finish="stop")
        wanted = [f for f in FILES if f in text]
        calls = [{"id": str(n), "name": "read_file", "arguments": json.dumps({"name": f})} for n, f in enumerate(wanted)]
        return Reply(tool_calls=calls, usage=USAGE, finish="tool_calls")


def plan(*groups):
    return "Here is the plan:\n" + json.dumps({"tasks": [{"goal": "report the number", "files": list(g)} for g in groups]})


class TeamTest(unittest.TestCase):
    def run_team(self, model):
        return run_team("Which numbers are there?", FILES, model, Limits(turns=5))

    def test_facts_arrive(self):
        """The facts of all workers arrive in the last call"""
        result = self.run_team(FakeModel(plan(["ant.txt", "bee.txt"], ["cat.txt", "dog.txt"])))
        self.assertEqual(result.status, "done")
        for number in ("10", "11", "12", "13"):
            self.assertIn(number, result.answer)

    def test_parallel(self):
        """The workers run at the same time"""
        model = FakeModel(plan(["ant.txt"], ["bee.txt"], ["cat.txt"], ["dog.txt"]))
        self.run_team(model)
        self.assertGreaterEqual(model.most, 3)

    def test_clean_context(self):
        """A worker gets its goal and its files, and nothing about the files of the others"""
        model = FakeModel(plan(["ant.txt", "bee.txt"], ["cat.txt", "dog.txt"]))
        self.run_team(model)
        self.assertFalse([p for p in model.prompts[1:-1] if "ant" in p and "dog" in p])

    def test_failed_worker(self):
        """A worker that failed is visible in the last call"""
        result = self.run_team(FakeModel(plan(["ant.txt", "bee.txt"], ["cat.txt", "dog.txt"]), broken_worker="cat.txt"))
        self.assertIn("blocked", result.answer.lower())

    def test_forgotten_file(self):
        """A file that the plan forgot is visible in the last call"""
        result = self.run_team(FakeModel(plan(["ant.txt", "bee.txt"], ["cat.txt"])))
        self.assertIn("dog", result.answer.split("Which numbers")[-1])

    def test_no_plan(self):
        """A lead without a usable plan ends the run as blocked"""
        for text in ("I will do it.", '{"tasks": []}', '{"tasks": [{"goal": "x", "files": ["ghost.txt"]}]}'):
            self.assertEqual(self.run_team(FakeModel(text)).status, "blocked", text)

    def test_steps(self):
        """The steps of the lead and of all workers are in the result, so the cost can be counted"""
        result = self.run_team(FakeModel(plan(["ant.txt", "bee.txt"], ["cat.txt", "dog.txt"])))
        calls = [s for s in result.steps if s["kind"] == "model"]
        self.assertEqual((len(calls), sum(s["read"] for s in calls)), (6, 600))
        self.assertEqual({s["who"] for s in result.steps}, {"lead: plan", "worker 1", "worker 2", "lead: join"})


if __name__ == "__main__":
    unittest.main(argv=[a for a in sys.argv if a != "solution"], verbosity=2)
