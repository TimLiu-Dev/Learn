"""M7 and E4: numbers that say whether a change helped."""

from __future__ import annotations


def recall_at_k(found: list[str], relevant: set[str], k: int) -> float:
    """Which part of the relevant chunks is among the first k found? relevant is never empty."""
    # TODO M7
    raise NotImplementedError("M7")


def reciprocal_rank(found: list[str], relevant: set[str]) -> float:
    """1 / (position of the first relevant chunk), counting from 1. No relevant chunk: 0."""
    # TODO M7
    raise NotImplementedError("M7")


def cohens_kappa(first: list[bool], second: list[bool]) -> float | None:
    """How far two judges agree beyond luck: (observed - expected) / (1 - expected).

    expected = P(both say yes by luck) + P(both say no by luck).
    Return None when expected is 1: both judges always gave the same single answer, so nothing was measured.
    """
    # TODO E4
    raise NotImplementedError("E4")
