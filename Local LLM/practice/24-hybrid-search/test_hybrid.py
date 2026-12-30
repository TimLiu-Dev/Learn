"""Checks for hybrid.py. They need no model.

    python3.11 test_hybrid.py              your file
    python3.11 test_hybrid.py --solution   the answer
"""
import json
import sys
import tempfile
import unittest
from pathlib import Path

if "--solution" in sys.argv:
    sys.argv.remove("--solution")
    sys.path.insert(0, str(Path(__file__).resolve().parent / "solution"))
from hybrid import HybridSearch, rrf


class ToyEmbedder:
    """Knows only three meanings: animal, vehicle, food."""
    dims = 3
    meanings = [("dog", "cat", "pet"), ("car", "bus", "drive"), ("bread", "soup", "eat")]

    def documents(self, texts):
        return [self.query(text) for text in texts]

    def query(self, text):
        return [sum(word in text.lower() for word in group) + 0.01 for group in self.meanings]


class ToyReranker:
    def scores(self, query, texts):
        return [1.0 if "best" in text else 0.1 for text in texts]


class HybridTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.folder = Path(self.temp.name)
        files = {"dog": "A dog sleeps.", "bus": "The bus is late.", "soup": "Hot soup, error E-4711.", "cat": "The best cat."}
        for name, text in files.items():
            (self.folder / f"{name}.md").write_text(text)

    def tearDown(self):
        self.temp.cleanup()

    def open(self, reranker=None):
        search = HybridSearch(":memory:", ToyEmbedder(), reranker)
        search.index(self.folder)
        return search

    def sources(self, results):
        return [r["source"] for r in results]

    def test_rrf(self):
        scores = rrf([["a", "b"], ["b", "c"]])
        self.assertEqual(sorted(scores, key=scores.get, reverse=True), ["b", "a", "c"])
        self.assertAlmostEqual(scores["b"], 1 / 62 + 1 / 61)

    def test_words_find_a_code(self):
        found = self.open().search_words("What is E-4711?")
        self.assertEqual(self.sources(found)[0], "soup.md")
        self.assertGreater(found[0]["score"], 0)

    def test_question_signs_are_harmless(self):
        self.assertEqual(self.open().search_words('"* - NOT ( : ?')[:1], [])

    def test_search_uses_meaning_and_words(self):
        search = self.open()
        self.assertIn("dog.md", self.sources(search.search("pet", k=2)))
        self.assertEqual(self.sources(search.search("drive E-4711", k=1)), ["soup.md"])
        self.assertEqual(set(search.search("pet", k=1)[0]), {"id", "text", "source", "score"})

    def test_reranker_has_the_last_word(self):
        self.assertEqual(self.sources(self.open(ToyReranker()).search("dog", k=1)), ["cat.md"])

    def test_both_ways_respect_permissions(self):
        (self.folder / "access.json").write_text(json.dumps({"soup": ["anna"], "": []}))
        search = self.open()
        self.assertEqual(search.search_words("soup"), [])
        self.assertEqual(search.search("soup"), [])
        self.assertEqual(self.sources(search.search("soup", user="anna")), ["soup.md"])


if __name__ == "__main__":
    unittest.main()
