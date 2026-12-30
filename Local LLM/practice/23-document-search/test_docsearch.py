"""Checks for docsearch.py. They need no model: a toy embedder counts letters.

    python3.11 test_docsearch.py              your file
    python3.11 test_docsearch.py --solution   the answer
"""
import json
import sys
import tempfile
import unittest
from pathlib import Path

if "--solution" in sys.argv:
    sys.argv.remove("--solution")
    sys.path.insert(0, str(Path(__file__).resolve().parent / "solution"))
from docsearch import DocSearch


class ToyEmbedder:
    """Three numbers: how often a, b and c are in the text."""
    dims = 3

    def documents(self, texts):
        return [self.query(text) for text in texts]

    def query(self, text):
        return [text.count(letter) + 0.01 for letter in "abc"]


class DocSearchTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.folder = Path(self.temp.name)
        self.search = DocSearch(":memory:", ToyEmbedder())

    def tearDown(self):
        self.temp.cleanup()

    def write(self, **files):
        for name, text in files.items():
            (self.folder / f"{name}.md").write_text(text)

    def test_index_counts_chunks(self):
        self.write(one="aaa", two="bbb")
        self.assertEqual(self.search.index(self.folder), 2)

    def test_best_result_first(self):
        self.write(one="aaa", two="bbb", three="aab")
        self.search.index(self.folder)
        found = self.search.search("a", k=2)
        self.assertEqual([r["source"] for r in found], ["one.md", "three.md"])
        self.assertEqual(set(found[0]), {"id", "text", "source", "score"})
        self.assertAlmostEqual(found[0]["score"], 1, places=2)
        self.assertGreater(found[0]["score"], found[1]["score"])

    def test_new_index_forgets_deleted_documents(self):
        self.write(one="aaa", two="bbb")
        self.search.index(self.folder)
        (self.folder / "one.md").unlink()
        self.search.index(self.folder)
        self.assertEqual([r["source"] for r in self.search.search("a", k=5)], ["two.md"])

    def test_filter_works_before_the_search(self):
        # Twenty secret files are nearer than the open one. A filter after the search would return nothing.
        self.write(**{f"secret{n}": "aaa" for n in range(20)}, open="aab")
        (self.folder / "access.json").write_text(json.dumps({"secret": ["anna"], "open": ["*"]}))
        self.search.index(self.folder)
        self.assertEqual([r["source"] for r in self.search.search("a", k=3)], ["open.md"])
        self.assertEqual([r["source"] for r in self.search.search("a", k=3, user="ben")], ["open.md"])
        self.assertEqual(len(self.search.search("a", k=3, user="anna")), 3)

    def test_document_without_a_rule_is_closed(self):
        self.write(open="aab", forgotten="aaa")
        (self.folder / "access.json").write_text(json.dumps({"open": ["*"]}))
        self.search.index(self.folder)
        self.assertEqual([r["source"] for r in self.search.search("a", k=5, user="anna")], ["open.md"])


if __name__ == "__main__":
    unittest.main()
