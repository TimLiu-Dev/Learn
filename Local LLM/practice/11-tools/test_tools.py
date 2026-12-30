"""Checks for toolkit.py and file_tools.py. No model needed.

    python test_tools.py                      your code
    ANSWER=solution python test_tools.py      the answer
"""
import json
import os
import sys
import tempfile
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE / os.environ.get("ANSWER", "")), str(HERE.parent)]
from file_tools import file_tools, safe_path
from llm import Reply
from toolkit import Stopped, Tool, answer, run_call, schemas

CITY = {"type": "object", "properties": {"city": {"type": "string"}, "days": {"type": "integer"}}, "required": ["city"]}


def weather(city, days=1):
    if city == "Atlantis":
        raise LookupError("unknown city")
    return {"city": city, "temp_c": 31}


TOOLS = [Tool("get_weather", "Weather in a city.", CITY, weather)]


def call(name="get_weather", id="call_1", **arguments):
    return {"id": id, "name": name, "arguments": json.dumps(arguments)}


class TestRunCall(unittest.TestCase):
    def content(self, one_call):
        message = run_call(one_call, TOOLS)
        self.assertEqual((message["role"], message["tool_call_id"]), ("tool", one_call["id"]))
        self.assertIsInstance(message["content"], str)
        return message["content"]

    def test_schemas(self):
        self.assertEqual(schemas(TOOLS), [{"type": "function", "function": {"name": "get_weather", "description": "Weather in a city.", "parameters": CITY}}])

    def test_good_call(self):
        self.assertEqual(json.loads(self.content(call(city="Hanoi"))), {"city": "Hanoi", "temp_c": 31})

    def test_mistakes_become_messages(self):
        for bad, word in [
            (call("get_wether", city="Hanoi"), "get_weather"),
            ({"id": "call_1", "name": "get_weather", "arguments": '{"city": "Han'}, "JSON"),
            ({"id": "call_1", "name": "get_weather", "arguments": "[1]"}, "object"),
            (call(days=2), "city"),
            (call(city="Hanoi", days="two"), "days"),
            (call(city="Hanoi", country="VN"), "country"),
            (call(city="Atlantis"), "unknown city"),
        ]:
            content = self.content(bad)
            self.assertTrue(content.startswith("Error: "), content)
            self.assertIn(word, content)

    def test_long_result(self):
        big = [Tool("get_weather", "", {"type": "object", "properties": {}}, lambda: "x" * 100_000)]
        content = run_call(call(), big)["content"]
        self.assertLess(len(content), 9000)
        self.assertIn("cut", content, "the model must know that something is missing")


class TestFiles(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name) / "notes"
        (self.root / "sub").mkdir(parents=True)
        (self.root / "a.md").write_text("\n".join(f"line {n}" for n in range(1, 251)))
        (self.root / "sub" / "b.md").write_text("hello")
        (Path(folder.name) / "secret.txt").write_text("password")
        (Path(folder.name) / "notes-old").mkdir()
        (Path(folder.name) / "notes-old" / "x.md").write_text("old")
        (self.root / "link.md").symlink_to(Path(folder.name) / "secret.txt")
        self.list_files, self.read_file = [tool.run for tool in file_tools(self.root)]

    def test_list(self):
        self.assertEqual(self.list_files().splitlines()[:1], ["a.md"])
        self.assertIn("sub/b.md", self.list_files())

    def test_read(self):
        self.assertEqual(self.read_file("sub/b.md"), "1: hello")

    def test_read_a_part(self):
        got = self.read_file("a.md", start=2, lines=2).splitlines()
        self.assertEqual(got[:2], ["2: line 2", "3: line 3"])
        self.assertIn("start=4", got[2])
        self.assertIn("247", got[2], "247 lines are left")
        self.assertEqual(self.read_file("a.md", start=249), "249: line 249\n250: line 250")

    def test_cannot_leave(self):
        for path in ("../secret.txt", str(self.root.parent / "secret.txt"), "sub/../../secret.txt", "../notes-old/x.md", "link.md"):
            with self.assertRaises(ValueError, msg=path):
                safe_path(self.root, path)
            with self.assertRaises(ValueError, msg=path):
                self.read_file(path)


class TestAnswer(unittest.TestCase):
    def ask_with(self, *replies):
        replies, self.seen = list(replies), []

        def ask(messages, tools):
            self.seen.append(list(messages))
            return replies.pop(0)
        return ask

    def test_two_calls_then_text(self):
        ask = self.ask_with(Reply(tool_calls=[call(city="Hanoi", id="a"), call("nope", id="b")], thinking="two calls", finish="tool_calls"), Reply(text="31 degrees", finish="stop"))
        text, messages = answer("Weather?", TOOLS, ask)
        self.assertEqual(text, "31 degrees")
        self.assertEqual([m["role"] for m in messages], ["system", "user", "assistant", "tool", "tool", "assistant"])
        self.assertEqual([m["tool_call_id"] for m in messages[3:5]], ["a", "b"])
        self.assertEqual(self.seen[1][2]["reasoning_content"], "two calls", "send the thinking back")

    def test_cut_answer_runs_nothing(self):
        runs = []
        tools = [Tool("get_weather", "", CITY, lambda city: runs.append(city) or "ok")]
        with self.assertRaises(Stopped):
            answer("Weather?", tools, self.ask_with(Reply(tool_calls=[call(city="Hanoi")], finish="length")))
        self.assertEqual(runs, [])

    def test_stops(self):
        with self.assertRaises(Stopped):
            answer("Weather?", TOOLS, self.ask_with(*[Reply(tool_calls=[call(city="Hanoi")], finish="tool_calls")] * 5), max_rounds=3)
        self.assertEqual(len(self.seen), 3)


if __name__ == "__main__":
    unittest.main()
