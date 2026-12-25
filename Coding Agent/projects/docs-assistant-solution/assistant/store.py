"""Milestone 2: chunks in PostgreSQL. Milestone 3 adds the word search."""

import os
from pathlib import Path

import psycopg
from psycopg_pool import ConnectionPool

from .chunk import Chunk
from .embed import SIZE
from .limit import SCHEMA as USAGE

SCHEMA = f"""
CREATE EXTENSION IF NOT EXISTS vector;
CREATE TABLE IF NOT EXISTS chunks (
    id text PRIMARY KEY,
    page text NOT NULL,
    heading text NOT NULL,
    text text NOT NULL,
    updated date NOT NULL,
    groups text[] NOT NULL,
    status text NOT NULL,
    embedding vector({SIZE}) NOT NULL,
    words tsvector GENERATED ALWAYS AS (to_tsvector('english', heading || ' ' || text)) STORED
);
CREATE INDEX IF NOT EXISTS chunks_words ON chunks USING gin (words);
"""
# No vector index: with some thousand chunks an exact search is fast and never misses a row. See lesson 0010.


def database_url() -> str:
    """DATABASE_URL if it is set. Otherwise a small PostgreSQL server that keeps its files in ~/.cache/ai-course/."""
    url = os.environ.get("DATABASE_URL")
    if not url:
        import pgserver

        # Not in the project folder: pgserver cannot start when the path contains a space.
        folder = Path.home() / ".cache" / "ai-course" / Path(__file__).resolve().parents[1].name
        folder.parent.mkdir(parents=True, exist_ok=True)
        url = pgserver.get_server(folder).get_uri()
    return url


def connect() -> psycopg.Connection:
    connection = psycopg.connect(database_url(), autocommit=True)
    connection.execute(SCHEMA)
    connection.execute(USAGE)
    return connection


def open_pool() -> ConnectionPool:
    """Several connections for the server. The pool tests a connection before it hands it out, and replaces a broken one.
    A hosted database closes connections when nobody uses them. A single one would then be dead until the next restart."""
    connect().close()  # creates the tables
    return ConnectionPool(database_url(), min_size=1, max_size=5, kwargs={"autocommit": True}, check=ConnectionPool.check_connection, open=True)


def as_vector(values: list[float]) -> str:
    """pgvector reads a vector from text such as [0.1,0.2]."""
    return "[" + ",".join(f"{v:.7g}" for v in values) + "]"


def save_page(db: psycopg.Connection, page: str, chunks: list[Chunk], vectors: list[list[float]]) -> None:
    """Replace all chunks of one page in a single transaction.

    If the page became shorter, its old chunks must disappear. If something fails in the middle,
    the old version of the page must still be there. Saving the same page twice changes nothing.

    How psycopg works: db.execute("DELETE FROM chunks WHERE page = %s", (page,)) sends the values separately from the SQL.
    "with db.transaction():" makes everything in the block one transaction. (Not "with db:", because that closes the connection.)
    The driver turns a list into a PostgreSQL array, but not a tuple: use list(chunk.groups). For the vector use as_vector(...) and %s::vector.
    zip(chunks, vectors, strict=True) fails when a vector is missing.
    """
    # >>> your part: save_page
    with db.transaction():
        db.execute("DELETE FROM chunks WHERE page = %s", (page,))
        for chunk, vector in zip(chunks, vectors, strict=True):
            db.execute(
                "INSERT INTO chunks (id, page, heading, text, updated, groups, status, embedding) VALUES (%s, %s, %s, %s, %s, %s, %s, %s::vector)",
                (chunk.id, chunk.page, chunk.heading, chunk.text, chunk.updated, list(chunk.groups), chunk.status, as_vector(vector)),
            )
    # <<< end


def _chunk(row) -> Chunk:
    return Chunk(row[0], row[1], row[2], row[3], str(row[4]), tuple(row[5]), row[6])


COLUMNS = "id, page, heading, text, updated, groups, status"


def vector_search(db: psycopg.Connection, vector: list[float], groups: list[str], limit: int = 10) -> list[Chunk]:
    """The chunks that are nearest to the vector, best first (cosine distance: the operator <=>).

    Only chunks that share a group with the user. The filter belongs in the WHERE clause:
    a filter after the search would return too few rows, and the text of others would already be in your program.
    Only status 'current', at most limit rows. Values go into the query as parameters, never with an f-string.
    Select the COLUMNS above, compare groups with "groups && %s::text[]", and make a Chunk of each row with _chunk(row).
    """
    # >>> your part: vector_search
    rows = db.execute(
        f"SELECT {COLUMNS} FROM chunks WHERE groups && %s::text[] AND status = 'current' ORDER BY embedding <=> %s::vector, id LIMIT %s",
        (groups, as_vector(vector), limit),
    )
    return [_chunk(row) for row in rows]
    # <<< end


def word_search(db: psycopg.Connection, question: str, groups: list[str], limit: int = 10) -> list[Chunk]:
    """The chunks that contain words of the question, best first, with the same two filters.

    websearch_to_tsquery('english', ...) needs all words, which is too strict for a question. Join the words with OR:
    websearch_to_tsquery understands "crash or rollout". Order by ts_rank(words, query), best first, at most limit rows.
    """
    # >>> your part: word_search
    words = " or ".join(w for w in "".join(c if c.isalnum() or c == "-" else " " for c in question).split() if w.lower() != "or")
    rows = db.execute(
        f"SELECT {COLUMNS} FROM chunks, websearch_to_tsquery('english', %s) AS query "
        "WHERE words @@ query AND groups && %s::text[] AND status = 'current' ORDER BY ts_rank(words, query) DESC, id LIMIT %s",
        (words, groups, limit),
    )
    return [_chunk(row) for row in rows]
    # <<< end


if __name__ == "__main__":
    # python -m assistant.store "What does level 3 earn?" all finance      the groups are optional, the default is: all
    import sys

    from .embed import embed_question

    db, vector, groups = connect(), embed_question(sys.argv[1]), sys.argv[2:] or ["all"]
    for chunk in vector_search(db, vector, groups, 5):
        print(f"{chunk.page:26} {chunk.heading}")
    print()
    plan = db.execute("EXPLAIN ANALYZE SELECT id FROM chunks WHERE groups && %s::text[] AND status = 'current' ORDER BY embedding <=> %s::vector LIMIT 5", (groups, as_vector(vector)))
    print("\n".join(line[:120] for (line,) in plan))
