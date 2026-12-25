"""Milestone 3: two searches, one list."""

from collections.abc import Callable

from .chunk import Chunk
from .embed import embed_question
from .store import vector_search, word_search


def fuse(rankings: list[list[Chunk]], k: int = 60) -> list[Chunk]:
    """Reciprocal rank fusion: a chunk gets 1 / (k + rank) from every list that contains it. Ranks start at 1.
    (In the lab, the lists contained ids. Here they contain chunks, so count by chunk.id and return the chunks.)
    Best sum first. Equal sums are ordered by id, so that the result is always the same."""
    # >>> your part: fuse
    scores: dict[str, float] = {}
    chunks: dict[str, Chunk] = {}
    for ranking in rankings:
        for rank, chunk in enumerate(ranking, 1):
            scores[chunk.id] = scores.get(chunk.id, 0) + 1 / (k + rank)
            chunks[chunk.id] = chunk
    return [chunks[i] for i in sorted(chunks, key=lambda i: (-scores[i], i))]
    # <<< end


def search(db, question: str, groups: list[str], limit: int = 5, embed: Callable[[str], list[float]] = embed_question) -> list[Chunk]:
    return fuse([vector_search(db, embed(question), groups), word_search(db, question, groups)])[:limit]


if __name__ == "__main__":
    # python -m assistant.search "What does FH-4012 mean?"      compares the two searches with their combination
    import sys

    from .store import connect

    db, question = connect(), sys.argv[1]
    lists = {"vector": vector_search(db, embed_question(question), ["all"]), "word": word_search(db, question, ["all"]), "both": search(db, question, ["all"])}
    for name, found in lists.items():
        print(f"{name:7}", ", ".join(chunk.id for chunk in found[:5]) or "nothing")
