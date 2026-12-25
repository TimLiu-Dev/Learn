"""M7 and E4: numbers that say whether a change helped."""

from __future__ import annotations


def recall_at_k(found: list[str], relevant: set[str], k: int) -> float:
    """Which part of the relevant chunks is among the first k found? relevant is never empty."""
    # >>> your part: M7
    return len(set(found[:k]) & relevant) / len(relevant)
    # <<< end


def reciprocal_rank(found: list[str], relevant: set[str]) -> float:
    """1 / (position of the first relevant chunk), counting from 1. No relevant chunk: 0."""
    # >>> your part: M7
    return next((1 / position for position, chunk_id in enumerate(found, 1) if chunk_id in relevant), 0.0)
    # <<< end


def cohens_kappa(first: list[bool], second: list[bool]) -> float | None:
    """How far two judges agree beyond luck: (observed - expected) / (1 - expected).

    expected = P(both say yes by luck) + P(both say no by luck).
    Return None when expected is 1: both judges always gave the same single answer, so nothing was measured.
    """
    # >>> your part: E4
    total = len(first)
    observed = sum(a == b for a, b in zip(first, second, strict=True)) / total
    yes_first, yes_second = sum(first) / total, sum(second) / total
    expected = yes_first * yes_second + (1 - yes_first) * (1 - yes_second)
    return None if expected == 1 else (observed - expected) / (1 - expected)
    # <<< end
