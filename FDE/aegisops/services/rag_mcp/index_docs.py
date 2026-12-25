"""Load every document in data/docs into the database. Given to you."""

from __future__ import annotations

import json
from pathlib import Path

import psycopg

from services.rag_mcp.chunking import chunk_markdown
from services.rag_mcp.embeddings import Embedder
from services.rag_mcp.retrieval import index_document

DOCS = Path(__file__).resolve().parents[2] / "data" / "docs"


def index_all(conn: psycopg.Connection, embedder: Embedder) -> None:
    for doc in json.loads((DOCS / "index.json").read_text()):
        chunks = chunk_markdown(doc["doc_id"], doc["title"], (DOCS / doc["file"]).read_text())
        index_document(conn, embedder, doc["tenant_id"], doc["doc_id"], chunks, doc["allowed_principals"])
