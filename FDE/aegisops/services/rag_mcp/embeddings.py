"""Turn text into 384 numbers. Given to you."""

from __future__ import annotations

import hashlib
import math
import os
import re
from typing import Protocol

DIMENSIONS = 384


class Embedder(Protocol):
    def embed(self, texts: list[str]) -> list[list[float]]: ...


class HashEmbedder:
    """Word matching, not meaning: "refund" and "money back" look unrelated to it.

    Tests use it because it is offline and always gives the same answer. Do not report quality measured with it.
    """

    def embed(self, texts: list[str]) -> list[list[float]]:
        return [self._embed_one(text) for text in texts]

    def _embed_one(self, text: str) -> list[float]:
        vector = [0.0] * DIMENSIONS
        for word in re.findall(r"[a-z0-9]+", text.lower()):
            vector[int.from_bytes(hashlib.sha256(word.encode()).digest()[:4]) % DIMENSIONS] += 1.0
        length = math.sqrt(sum(x * x for x in vector))
        # A zero vector has no direction, and cosine distance to it is undefined.
        return [x / length for x in vector] if length else [1.0] + [0.0] * (DIMENSIONS - 1)


class FastEmbedEmbedder:
    """Real semantic vectors from a small open model that runs on your computer."""

    def __init__(self) -> None:
        from fastembed import TextEmbedding

        self._model = TextEmbedding("BAAI/bge-small-en-v1.5")

    def embed(self, texts: list[str]) -> list[list[float]]:
        return [vector.tolist() for vector in self._model.embed(texts)]


def embedder_from_env() -> Embedder:
    return FastEmbedEmbedder() if os.environ.get("AEGIS_EMBEDDER") == "fastembed" else HashEmbedder()
