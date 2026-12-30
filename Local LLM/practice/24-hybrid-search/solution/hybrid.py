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
    scores = {}
    for ranking in rankings:
        for place, item in enumerate(ranking, 1):
            scores[item] = scores.get(item, 0) + 1 / (k + place)
    return scores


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
        rows = self.db.execute(
            """SELECT chunks.id, chunks.text, chunks.source, bm25(words)
               FROM words JOIN chunks ON chunks.nr = words.rowid
               WHERE words MATCH ? AND chunks.source IN (SELECT source FROM readers WHERE user IN ('*', ?))
               ORDER BY bm25(words) LIMIT ?""", (words, user, k))
        # SQLite returns a negative number for a good match. We turn it around.
        return [{"id": i, "text": text, "source": source, "score": -score} for i, text, source, score in rows]

    def search(self, query, k=5, user=None):
        lists = [self.search_vectors(query, self.candidates, user), self.search_words(query, self.candidates, user)]
        scores = rrf([[r["id"] for r in results] for results in lists])
        found = {r["id"]: r for results in lists for r in results}
        best = [{**found[i], "score": scores[i]} for i in sorted(scores, key=scores.get, reverse=True)[: self.candidates]]
        if self.reranker:
            for result, score in zip(best, self.reranker.scores(query, [r["text"] for r in best])):
                result["score"] = score
            best.sort(key=lambda r: r["score"], reverse=True)
        return best[:k]
