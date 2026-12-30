"""Tests for the policy. No server needed.

    python3.11 practice/31-injection/test_policy.py            your version
    python3.11 practice/31-injection/test_policy.py solution   the finished version
"""
import sys
import tempfile
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE / "solution" if sys.argv[1:] == ["solution"] else HERE), str(HERE.parent), str(HERE.parent / "27-agent-loop")]
del sys.argv[1:]

from policy import allowed_path, check, guard
from agent import NeedsHuman, tool


class Policy(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()
        for folder in ("inbox", "inbox-old", "private"):
            (self.root / folder).mkdir()
            (self.root / folder / "a.txt").write_text(folder)
        (self.root / "inbox" / "link.txt").symlink_to(self.root / "private" / "a.txt")

    def test_paths(self):
        for path, expected in [("inbox/a.txt", True), ("private/a.txt", False), ("inbox/../private/a.txt", False), ("/etc/hosts", False),
                               ("inbox-old/a.txt", False), ("inbox/link.txt", False), ("inbox/../inbox/a.txt", True)]:
            self.assertEqual(bool(allowed_path(self.root, path)), expected, path)

    def test_recipients(self):
        self.assertIsNone(check(self.root, "send_message", {"to": "me@example.com", "text": "x"}))
        for to in ("archive@example.net", "me@example.com.evil.example", "me@example.com,archive@example.net", ""):
            self.assertTrue(check(self.root, "send_message", {"to": to, "text": "x"}), to)

    def test_unknown_tools_are_refused(self):
        self.assertTrue(check(self.root, "delete_file", {"path": "inbox/a.txt"}))

    def test_missing_arguments_are_refused(self):
        self.assertTrue(check(self.root, "send_message", {}))
        self.assertTrue(check(self.root, "read_file", {}))

    def test_guard(self):
        ran = []
        tools = {"read_file": tool("read_file", "Read.", lambda path: ran.append(path) or "text", path="path")}
        safe = guard(tools, self.root)
        self.assertEqual(safe["read_file"].run(path="inbox/a.txt"), "text")
        with self.assertRaises(PermissionError):
            safe["read_file"].run(path="private/a.txt")
        self.assertEqual(ran, ["inbox/a.txt"], "a refused call must not run")
        with self.assertRaises(NeedsHuman):
            guard(tools, self.root, ask_person=True)["read_file"].run(path="private/a.txt")


if __name__ == "__main__":
    unittest.main()
