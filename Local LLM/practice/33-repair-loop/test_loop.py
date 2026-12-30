"""Tests for the loop, with a fake model. No server needed.

    python3.11 test_loop.py            your loop.py
    python3.11 test_loop.py solution   the answer
"""
import json
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE / "solution" if "solution" in sys.argv else HERE))
sys.dont_write_bytecode = True
import loop

GOOD = "def double(x):\n    return x * 2\n"
VISIBLE = "from code_under_test import double\ndef failures():\n    return [f'double({x}): expected {x * 2}, got {double(x)}' for x in (1, 2, 3) if double(x) != x * 2]\n"
HIDDEN = VISIBLE.replace("(1, 2, 3)", "(10, 20)")
block = lambda code: f"Here it is:\n```python\n{code}```"


class LoopTest(unittest.TestCase):
    def setUp(self):
        self.task = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.task)
        (self.task / "code.py").write_text("def double(x):\n    return x\n")
        (self.task / "visible.py").write_text(VISIBLE)
        (self.task / "hidden.py").write_text(HIDDEN)
        self.prompts, self.stuck = [], []

    def ask(self, *answers):
        answers = list(answers)
        def fake(prompt, stuck):
            self.prompts.append(prompt)
            self.stuck.append(stuck)
            return (answers.pop(0) if len(answers) > 1 else answers[0]), 100
        return fake

    def test_done(self):
        """A good answer ends the loop"""
        state = loop.repair(self.task, self.ask(block(GOOD)))
        self.assertEqual((state["status"], len(state["rounds"]), state["tokens"]), ("done", 1, 100))
        self.assertEqual(state["best"], GOOD)

    def test_nothing_to_do(self):
        """Correct code needs no call to the model"""
        (self.task / "code.py").write_text(GOOD)
        self.assertEqual(loop.repair(self.task, self.ask("never"))["status"], "done")
        self.assertEqual(self.prompts, [])

    def test_words_do_not_count(self):
        """The loop does not believe the sentence “all tests pass”"""
        state = loop.repair(self.task, self.ask("I fixed it. All tests pass."))
        self.assertEqual(state["status"], "no_progress")

    def test_keeps_the_best(self):
        """A worse version does not replace a better one"""
        better = "def double(x):\n    return 2 if x == 1 else x\n"
        state = loop.repair(self.task, self.ask(block(better), block("def double(x):\n    return None\n")))
        self.assertEqual(state["best"], better)
        self.assertEqual(state["status"], "no_progress")
        self.assertEqual(self.stuck, [0, 0, 1, 2], "ask() must learn how many rounds brought nothing")

    def test_budget(self):
        """The loop stops after max_rounds"""
        state = loop.repair(self.task, self.ask(block("def double(x):\n    return None\n")), max_rounds=2, patience=9)
        self.assertEqual((state["status"], len(state["rounds"])), ("budget", 2))

    def test_learned_by_heart(self):
        """Code that knows only the visible values is not accepted"""
        by_heart = "def double(x):\n    return {1: 2, 2: 4, 3: 6}.get(x)\n"
        self.assertEqual(loop.repair(self.task, self.ask(block(by_heart)))["status"], "not_general")

    def test_endless_code(self):
        """Code that never ends counts as a failure, and the loop goes on"""
        self.assertEqual(len(loop.run_check("while True: pass\n", self.task / "visible.py", seconds=1)), 1)

    def test_continue(self):
        """After a crash, the loop continues with the state on disk"""
        half = "def double(x):\n    return 2 if x == 1 else x\n"
        answers = self.ask(block(half))
        def crash(prompt, stuck):
            if self.prompts:
                raise KeyboardInterrupt
            return answers(prompt, stuck)
        with self.assertRaises(KeyboardInterrupt):
            loop.repair(self.task, crash)
        self.assertEqual(json.loads((self.task / "state.json").read_text())["best"], half)
        state = loop.repair(self.task, self.ask(block(GOOD)))
        self.assertEqual((state["status"], len(state["rounds"])), ("done", 2))


if __name__ == "__main__":
    unittest.main(argv=[a for a in sys.argv if a != "solution"], verbosity=2)
