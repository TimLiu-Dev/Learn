"""How often is a passage with the answer among the first k results?

    python3.11 evaluate.py ../../research [--model qwen3] [--dims 256] [--solution]
"""
import argparse
import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
if "--solution" in sys.argv:
    sys.path.insert(0, str(HERE / "solution"))
from docsearch import DocSearch
from embedder import Embedder

parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
parser.add_argument("folder")
parser.add_argument("--dims", type=int, default=512)
parser.add_argument("--model", default="gemma", help="gemma or qwen3")
parser.add_argument("--server-model", help="use the embedding model of your server (LLM_BASE) instead of Python")
parser.add_argument("--solution", action="store_true")
args = parser.parse_args()

search = DocSearch(":memory:", Embedder(args.dims, args.model, args.server_model))
print(f"{search.index(args.folder)} chunks, {args.model}, {args.dims} numbers per vector")

questions = [q for q in json.loads((HERE / "questions.json").read_text(encoding="utf-8")) if q["relevant"]]
ranks = {"word": [], "meaning": []}
for q in questions:
    results = search.search(q["question"], k=10)
    # A result is right if it contains the marked text. So the test survives a new way of cutting chunks.
    rank = next((n for n, r in enumerate(results, 1) if any(text in r["text"] for text in q["relevant"])), None)
    ranks[q["kind"]].append(rank)
    if rank is None or rank > 5:
        print(f"  {'not in the first 10' if rank is None else f'place {rank}':<20} {q['question']}")
for kind, places in {**ranks, "all": ranks["word"] + ranks["meaning"]}.items():
    hits = "   ".join(f"@{k} {sum(1 for p in places if p and p <= k):>2}" for k in (1, 3, 5, 10))
    print(f"{kind:<8} {len(places):>2} questions, found {hits}")
