"""M5 and E1: find the chunks that answer a question and that this person may read."""

from __future__ import annotations

from typing import Any

import psycopg

from services.db import tenant_transaction
from services.rag_mcp.chunking import Chunk
from services.rag_mcp.embeddings import Embedder


def index_document(
    conn: psycopg.Connection,
    embedder: Embedder,
    tenant_id: str,
    doc_id: str,
    chunks: list[Chunk],
    allowed_principals: list[str],
) -> None:
    """Replace every stored chunk of one document, in one transaction.

    Embed section + newline + body, not the body alone. Delete the old chunks first: a shorter new version must
    not leave old text behind. Pass a vector to PostgreSQL as text: str(list) with a ::vector cast.
    """
    # TODO M5
    raise NotImplementedError("M5")


def hybrid_search(
    conn: psycopg.Connection,
    embedder: Embedder,
    tenant_id: str,
    principals: list[str],
    question: str,
    top_k: int = 5,
) -> list[dict[str, Any]]:
    """Return the best chunks as dicts with chunk_id, doc_id, section, body and score, best first.

    Run two searches in one SQL statement and join them with Reciprocal Rank Fusion:
    - words:   PostgreSQL full-text search. Join the words with OR, so one missing word does not hide a chunk.
    - meaning: cosine distance (<=>) between the question vector and the chunk vector.
    Take the best 20 of each. Score = sum of 1 / (60 + rank), as a Python float: cast it with
    ::float8, because PostgreSQL gives a Decimal. Break ties by chunk_id.

    M5: only this tenant. E1: also only chunks whose allowed_principals overlap (&&) the caller's principals.
    Both filters belong inside BOTH searches, before their LIMIT. Filtering afterwards can leave nothing.
    """
    # TODO M5, then E1
    raise NotImplementedError("M5, then E1")
