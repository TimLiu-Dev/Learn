"""Compare words, vectors, hybrid and hybrid with reranker on the questions of Lesson 23.

    python3.11 evaluate.py ../../research [--solution]
"""
import json
import sys
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
if "--solution" in sys.argv:
    sys.argv.remove("--solution")
    sys.path.insert(0, str(HERE / "solution"))
from hybrid import HybridSearch  # this also finds the files of Lesson 23
from embedder import Embedder
from metrics import ndcg_at, recall_at, reciprocal_rank
from reranker import Reranker

questions = json.loads((HERE.parent / "23-document-search" / "questions.json").read_text(encoding="utf-8"))
search = HybridSearch(":memory:", Embedder())
print(f"{search.index(sys.argv[1])} chunks")
reranked = HybridSearch(":memory:", search.embedder, Reranker())
reranked.db = search.db
methods = {"words": search.search_words, "vectors": search.search_vectors, "hybrid": search.search, "hybrid + reranker": reranked.search}

print(f"{'':<18} {'kind':<8} recall@1  recall@5  MRR@10  nDCG@10  ms per question")
for name, method in methods.items():
    for kind in ("word", "meaning"):
        chosen = [q for q in questions if q["kind"] == kind]
        start = time.perf_counter()
        lists = [[any(text in r["text"] for text in q["relevant"]) for r in method(q["question"], k=10)] for q in chosen]
        ms = (time.perf_counter() - start) * 1000 / len(chosen)
        mean = lambda numbers: sum(numbers) / len(chosen)
        # "found" means here: at least one passage with the answer. So the number of right passages is 1.
        first = [[ok and not any(right[:place]) for place, ok in enumerate(right)] for right in lists]
        print(f"{name:<18} {kind:<8} {mean(recall_at(r, 1) for r in first):>7.0%} {mean(recall_at(r, 5) for r in first):>9.0%}"
              f" {mean(map(reciprocal_rank, first)):>8.2f} {mean(ndcg_at(r, 10) for r in first):>8.2f} {ms:>10.0f}")
