"""Tests for the agent loop. They use a fake model, so they need no server.

    python3.11 practice/27-agent-loop/test_agent.py          your version, my_agent.py
    python3.11 practice/27-agent-loop/test_agent.py agent    the finished version, agent.py
"""
import importlib
import sys
import time
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE.parent)]

from agent import Limits, NeedsHuman, tool
from llm import Reply

run_agent = importlib.import_module(sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "my_agent").run_agent


def says(text, **more):
    return Reply(text=text, finish="stop", usage={"prompt_tokens": 100, "completion_tokens": 10}, **more)


def calls(name, arguments="{}"):
    return Reply(tool_calls=[{"id": "c1", "name": name, "arguments": arguments}], finish="tool_calls",
                 usage={"prompt_tokens": 100, "completion_tokens": 10})


class FakeChat:
    """Gives prepared replies. The last one is repeated for ever."""

    def __init__(self, *replies, wait=0):
        self.replies, self.wait, self.requests = list(replies), wait, []

    def __call__(self, messages, model=None, timeout=600, **options):
        self.requests.append([dict(m) for m in messages])
        time.sleep(self.wait)
        return self.replies.pop(0) if len(self.replies) > 1 else self.replies[0]


def pay(amount):
    raise NeedsHuman(f"May I pay {amount} euros?")


counter = iter(range(1000))
TOOLS = {
    "add": tool("add", "Add two numbers.", lambda a, b: int(a) + int(b), a="first", b="second"),
    "next": tool("next", "A new number each time.", lambda: next(counter)),
    "long": tool("long", "A long text.", lambda: "x" * 50_000),
    "pay": tool("pay", "Pay money.", pay, amount="euros"),
}


class AgentLoop(unittest.TestCase):
    def test_done(self):
        chat = FakeChat(calls("add", '{"a": "2", "b": "3"}'), says("It is 5."))
        result = run_agent("2 + 3?", TOOLS, chat, Limits())
        self.assertEqual((result.status, result.answer), ("done", "It is 5."))
        self.assertEqual([s["kind"] for s in result.steps], ["model", "tool", "model"])
        self.assertEqual(chat.requests[1][-1], {"role": "tool", "tool_call_id": "c1", "content": "5"})
        self.assertEqual(chat.requests[1][-2]["role"], "assistant", "the request of the model must stay in the history")

    def test_tool_errors_go_back_to_the_model(self):
        for bad in (calls("nothing"), calls("add", '{"a": 1'), calls("add", '{"a": "x", "b": "y"}')):
            chat = FakeChat(bad, says("sorry"))
            result = run_agent("t", TOOLS, chat, Limits())
            self.assertEqual(result.status, "done")
            self.assertFalse(result.steps[1]["ok"])
            self.assertIn("Error", chat.requests[1][-1]["content"])

    def test_turn_limit(self):
        result = run_agent("t", TOOLS, FakeChat(calls("next")), Limits(turns=4))
        self.assertEqual(result.status, "budget")
        self.assertEqual(sum(s["kind"] == "model" for s in result.steps), 4)

    def test_token_limit(self):
        result = run_agent("t", TOOLS, FakeChat(calls("next")), Limits(turns=50, tokens=300))
        self.assertEqual(result.status, "budget")
        self.assertEqual(sum(s["kind"] == "model" for s in result.steps), 3, "110, 220, 330 tokens: stop after three calls")

    def test_time_limit(self):
        start = time.monotonic()
        result = run_agent("t", TOOLS, FakeChat(calls("next"), wait=0.05), Limits(turns=1000, tokens=10**9, seconds=0.3))
        self.assertEqual(result.status, "budget")
        self.assertLess(time.monotonic() - start, 1)

    def test_same_call_same_result(self):
        result = run_agent("t", TOOLS, FakeChat(calls("add", '{"a": "1", "b": "1"}')), Limits(turns=10, repeats=3))
        self.assertEqual(result.status, "blocked")
        self.assertEqual(sum(s["kind"] == "tool" for s in result.steps), 3)

    def test_same_call_new_result_is_progress(self):
        chat = FakeChat(*[calls("next")] * 5, says("ready"))
        self.assertEqual(run_agent("t", TOOLS, chat, Limits(repeats=3)).status, "done")

    def test_cut_reply_runs_no_tool(self):
        cut = calls("add", '{"a": "1", "b": "1"}')
        cut.finish = "length"
        result = run_agent("t", TOOLS, FakeChat(cut), Limits())
        self.assertEqual(result.status, "budget")
        self.assertEqual([s["kind"] for s in result.steps], ["model"])

    def test_blocked(self):
        for text in ("BLOCKED: no file", "  "):
            self.assertEqual(run_agent("t", TOOLS, FakeChat(says(text)), Limits()).status, "blocked")

    def test_needs_human(self):
        result = run_agent("t", TOOLS, FakeChat(calls("pay", '{"amount": "20"}')), Limits())
        self.assertEqual((result.status, result.answer), ("needs_human", "May I pay 20 euros?"))

    def test_long_results_are_cut(self):
        chat = FakeChat(calls("long"), says("ok"))
        run_agent("t", TOOLS, chat, Limits(result_chars=1000))
        self.assertLess(len(chat.requests[1][-1]["content"]), 1100)


if __name__ == "__main__":
    unittest.main()
