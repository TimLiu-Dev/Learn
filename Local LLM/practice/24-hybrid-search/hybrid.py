"""Word search and vector search together, with an optional reranker. Same interface as DocSearch.

    search = HybridSearch("docs.db", Embedder())                # hybrid
    search = HybridSearch("docs.db", Embedder(), Reranker())    # hybrid, then reranked
"""
import re
import sys
from pathlib import Path

# The finished files of Lesson 23. To use your own docsearch.py, delete the line with "solution".
PRACTICE = next(p for p in Path(__file__).resolve().parents if p.name == "practice")
sys.path.append(str(PRACTICE / "23-document-search" / "solution"))
sys.path.append(str(PRACTICE / "23-document-search"))
from docsearch import DocSearch


def rrf(rankings, k=60):
    """Reciprocal rank fusion: {id: score} from several lists of ids, each with the best id first."""
    # TODO 1: every list gives an id 1 / (k + place) points. The first place is 1. Add the points of all lists.
    raise NotImplementedError("rrf")


class HybridSearch(DocSearch):
    def __init__(self, path, embedder, reranker=None, candidates=20):
        super().__init__(path, embedder)
        self.reranker = reranker
        self.candidates = candidates

    def index(self, folder):
        count = super().index(folder)
        with self.db:
            # FTS5 is the word search inside SQLite. It reads the text from the table `chunks`, without a second copy.
            self.db.execute("DROP TABLE IF EXISTS words")
            self.db.execute("CREATE VIRTUAL TABLE words USING fts5(text, content='chunks', content_rowid='nr')")
            self.db.execute("INSERT INTO words(words) VALUES ('rebuild')")
        return count

    def search_vectors(self, query, k=5, user=None):
        return super().search(query, k, user)

    def search_words(self, query, k=5, user=None):
        # Quotes around every word: otherwise FTS5 reads "-", ":" and "NOT" as commands.
        words = " OR ".join(f'"{word}"' for word in re.findall(r"\w+", query))
        if not words:
            return []
        # TODO 2: SELECT id, text, source and bm25(words) FROM words JOIN chunks ON chunks.nr = words.rowid
        #         WHERE words MATCH ?   (the parameter is the text in `words`), ORDER BY bm25(words), LIMIT ?
        #         bm25() is negative, and the smallest number is the best match. Return score = -bm25.
        # TODO 3: this is a second way to the documents, so it needs the permission rule of Lesson 23 again.
        raise NotImplementedError("search_words")

    def search(self, query, k=5, user=None):
        # TODO 4: 1. get self.candidates results from both searches
        #         2. fuse the two lists of ids with rrf(), and keep the best self.candidates results, with their new score
        #         3. if there is a self.reranker, replace each score by self.reranker.scores(query, texts) and sort again
        #         4. return the first k
        raise NotImplementedError("search")
