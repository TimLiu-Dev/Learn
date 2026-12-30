"""Tests for the graph, with a fake model. No server needed.

    .venv/bin/python test_graph.py            your graph.py
    .venv/bin/python test_graph.py solution   the answer
"""
import shutil
import sys
import tempfile
import threading
import time
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.dont_write_bytecode = True
sys.path.insert(0, str(HERE / "solution" if "solution" in sys.argv else HERE))
import graph

VISIBLE = "from code_under_test import double\ndef failures():\n    return [f'double({x}): got {double(x)}' for x in (1, 2, 3) if double(x) != x * 2]\n"
version = lambda *known: f"```python\ndef double(x):\n    return x * 2 if x in {known} else None\n```"
START = "def double(x):\n    return None\n"


class GraphTest(unittest.TestCase):
    def setUp(self):
        self.task = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.task)
        (self.task / "visible.py").write_text(VISIBLE)
        self.calls, self.lock = 0, threading.Lock()

    def run_graph(self, *answers, **options):
        def ask(prompt, stuck):
            with self.lock:
                self.calls += 1
                return answers[min(self.calls, len(answers)) - 1], 10
        app = graph.build(ask, **options)
        return app.invoke({"task": str(self.task), "code": START, "round": 0}, {"max_concurrency": 1, "recursion_limit": 30})

    def test_nodes(self):
        """The graph has the nodes check, propose and choose"""
        self.assertLessEqual({"check", "propose", "choose"}, set(graph.build(lambda p, s: ("", 0)).get_graph().nodes))

    def test_finished_at_once(self):
        """Correct code ends the graph without a call to the model"""
        app = graph.build(lambda p, s: self.fail("the model was called"))
        final = app.invoke({"task": str(self.task), "code": "def double(x):\n    return x * 2\n", "round": 0})
        self.assertEqual(final["failures"], [])

    def test_best_candidate(self):
        """The best of three candidates is kept"""
        final = self.run_graph(version(1), version(1, 2, 3), version())
        self.assertEqual((final["failures"], self.calls, final["round"]), ([], 3, 1))

    def test_cycle(self):
        """The next round starts from the best version"""
        final = self.run_graph(version(), version(1, 2), version(1), version(1, 2, 3))
        self.assertEqual((final["failures"], self.calls, final["round"]), ([], 6, 2))

    def test_gives_up(self):
        """After max_rounds the graph ends, with the best version"""
        final = self.run_graph(version(1), version(), max_rounds=2)
        self.assertEqual((len(final["failures"]), final["round"], self.calls), (2, 2, 6))

    def test_list_is_empty_again(self):
        """Candidates of an old round do not stay in the state"""
        self.assertEqual(self.run_graph(version(), max_rounds=2)["candidates"], [])

    def test_notes(self):
        """The second round learns from the first one: its prompt has the failures of the other versions"""
        prompts = []
        def ask(prompt, stuck):
            prompts.append(prompt)
            return version(2, 3), 10  # fails only for 1
        graph.build(ask, width=1, max_rounds=2).invoke({"task": str(self.task), "code": version(1, 2).split("\n", 1)[1].rsplit("\n", 1)[0], "round": 0})
        self.assertIn("double(3)", prompts[0])
        self.assertIn("double(1)", prompts[1], "expected the failure of the rejected version in the second prompt")

    def test_parallel(self):
        """The candidates of one round run at the same time"""
        def slow(prompt, stuck):
            self.calls += 1
            time.sleep(0.4)
            return version(1, 2, 3), 10
        app = graph.build(slow, width=4)
        begin = time.monotonic()
        app.invoke({"task": str(self.task), "code": START, "round": 0}, {"max_concurrency": 4})
        seconds = time.monotonic() - begin
        self.assertEqual(self.calls, 4)
        self.assertLess(seconds, 1.5, "4 calls of 0.4 seconds took too long: are they one after the other?")


if __name__ == "__main__":
    unittest.main(argv=[a for a in sys.argv if a != "solution"], verbosity=2)
