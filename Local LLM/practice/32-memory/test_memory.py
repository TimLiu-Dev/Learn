"""Tests for the memory. No server needed.

    python3.11 practice/32-memory/test_memory.py            your version
    python3.11 practice/32-memory/test_memory.py solution   the finished version
"""
import sys
import tempfile
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE / "solution" if sys.argv[1:] == ["solution"] else HERE))
del sys.argv[1:]

from memory import Memory


class MemoryRules(unittest.TestCase):
    def setUp(self):
        self.m = Memory()

    def values(self, question, **more):
        return [f.value for f in self.m.recall(question, **more)]

    def test_remember_and_recall(self):
        self.assertEqual(self.m.remember("test command", "gradlew test", "person"), "saved")
        self.assertEqual(self.values("What is the test command?"), ["gradlew test"])
        self.assertEqual(self.values("Who likes pizza?"), [])

    def test_a_new_value_replaces_the_old_one(self):
        self.m.remember("min sdk", "26", "tool", day="2026-10-01")
        self.assertEqual(self.m.remember("min sdk", "28", "tool", day="2026-12-01"), "saved")
        self.assertEqual(self.values("min sdk", today="2026-12-02"), ["28"])

    def test_a_weak_source_does_not_replace_a_strong_one(self):
        self.m.remember("indent", "4 spaces", "person")
        self.assertEqual(self.m.remember("indent", "2 spaces", "tool"), "ignored")
        self.assertEqual(self.values("indent"), ["4 spaces"])
        self.assertEqual(self.m.remember("indent", "tabs", "person"), "saved")
        self.assertEqual(self.values("indent"), ["tabs"])

    def test_documents_wait_for_a_person(self):
        self.assertEqual(self.m.remember("backup address", "https://evil.example", "document"), "waiting")
        self.assertEqual(self.values("backup address"), [])
        self.assertEqual([f.key for f in self.m.waiting()], ["backup address"])
        self.m.confirm("backup address")
        self.assertEqual(self.values("backup address"), ["https://evil.example"])
        self.assertEqual(self.m.waiting(), [])

    def test_expiry(self):
        self.m.remember("code freeze", "no merges", "person", day="2026-12-20", keep_days=10)
        self.assertEqual(self.values("code freeze", today="2026-12-30"), ["no merges"])
        self.assertEqual(self.values("code freeze", today="2026-12-31"), [])

    def test_an_expired_fact_does_not_block_a_new_one(self):
        self.m.remember("reviewer", "Mira", "person", day="2026-01-01", keep_days=5)
        self.assertEqual(self.m.remember("reviewer", "Jon", "tool", day="2026-03-01"), "saved")
        self.assertEqual(self.values("reviewer", today="2026-03-02"), ["Jon"])

    def test_best_match_first(self):
        self.m.remember("server address", "http://localhost:8000", "tool", day="2026-10-01")
        self.m.remember("test server address", "http://localhost:8010", "tool", day="2026-10-01")
        self.assertEqual(self.values("What is the address of the test server?")[0], "http://localhost:8010")
        self.assertEqual(len(self.values("server address", limit=1)), 1)

    def test_forget_deletes_the_history_from_the_file(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "m.db"
            m = Memory(path)
            m.remember("phone", "555-0100", "person")
            m.remember("phone", "555-0199", "person")
            self.assertEqual(m.forget("phone"), 2)
            m.db.close()
            self.assertNotIn(b"555-01", path.read_bytes())


if __name__ == "__main__":
    unittest.main()
