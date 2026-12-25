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
    # >>> your part: M5
    vectors = embedder.embed([f"{chunk.section}\n{chunk.body}" for chunk in chunks])
    with tenant_transaction(conn, tenant_id):
        conn.execute("DELETE FROM doc_chunks WHERE tenant_id = %s AND doc_id = %s", (tenant_id, doc_id))
        with conn.cursor() as cursor:
            cursor.executemany(
                """
                INSERT INTO doc_chunks (tenant_id, chunk_id, doc_id, section, body, allowed_principals, embedding)
                VALUES (%s, %s, %s, %s, %s, %s, %s::vector)
                """,
                [
                    (
                        tenant_id,
                        chunk.chunk_id,
                        doc_id,
                        chunk.section,
                        chunk.body,
                        allowed_principals,
                        str(vector),
                    )
                    for chunk, vector in zip(chunks, vectors, strict=True)
                ],
            )
    # <<< end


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
    # >>> your part: M5, then E1
    vector = str(embedder.embed([question])[0])
    with tenant_transaction(conn, tenant_id):
        return conn.execute(
            """
            WITH query AS (
                SELECT replace(plainto_tsquery('english', %(question)s)::text, '&', '|')::tsquery AS words
            ),
            by_words AS (
                SELECT chunk_id, row_number() OVER (ORDER BY ts_rank_cd(tsv, words) DESC, chunk_id) AS rank
                FROM doc_chunks, query
                WHERE tenant_id = %(tenant)s AND allowed_principals && %(principals)s::text[] AND tsv @@ words
                ORDER BY rank LIMIT 20
            ),
            by_meaning AS (
                SELECT chunk_id, row_number() OVER (ORDER BY embedding <=> %(vector)s::vector, chunk_id) AS rank
                FROM doc_chunks
                WHERE tenant_id = %(tenant)s AND allowed_principals && %(principals)s::text[]
                ORDER BY rank LIMIT 20
            ),
            fused AS (
                SELECT chunk_id, sum(1.0 / (60 + rank)) AS score
                FROM (SELECT * FROM by_words UNION ALL SELECT * FROM by_meaning) AS ranked
                GROUP BY chunk_id
            )
            SELECT chunk_id, doc_id, section, body, score::float8 AS score
            FROM fused JOIN doc_chunks USING (chunk_id)
            WHERE tenant_id = %(tenant)s
            ORDER BY score DESC, chunk_id
            LIMIT %(top_k)s
            """,
            {
                "question": question,
                "vector": vector,
                "tenant": tenant_id,
                "principals": principals,
                "top_k": top_k,
            },
        ).fetchall()
    # <<< end
