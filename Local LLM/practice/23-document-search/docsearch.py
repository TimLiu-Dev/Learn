"""Search in a folder of documents by meaning. One SQLite file holds everything.

    search = DocSearch("docs.db", Embedder())
    search.index("../../research")
    search.search("Who is buying Hugging Face?", k=5)
    -> [{"id", "text", "source", "score"}, ...]   best first
"""
import json
import sqlite3
from pathlib import Path

import sqlite_vec

from chunks import read_folder


class DocSearch:
    def __init__(self, path, embedder):
        self.embedder = embedder
        self.db = sqlite3.connect(path, check_same_thread=False)
        self.db.enable_load_extension(True)
        sqlite_vec.load(self.db)
        self.db.enable_load_extension(False)

    def index(self, folder):
        """Read every document again and replace the old index. Returns the number of chunks."""
        chunks = read_folder(folder)
        vectors = self.embedder.documents([chunk["text"] for chunk in chunks])
        with self.db:  # one transaction: a crash in the middle keeps the old index
            for table in ("chunks", "vectors", "readers"):
                self.db.execute(f"DROP TABLE IF EXISTS {table}")
            self.db.execute("CREATE TABLE chunks (nr INTEGER PRIMARY KEY, id TEXT, source TEXT, text TEXT)")
            self.db.execute("CREATE TABLE readers (source TEXT, user TEXT)")
            self.db.execute(
                f"CREATE VIRTUAL TABLE vectors USING vec0(embedding float[{self.embedder.dims}] distance_metric=cosine)")
            # TODO 1: write one row into `chunks` and one row into `vectors` for every chunk.
            # Both rows need the same number: nr in `chunks`, rowid in `vectors`. Start with 1.
            # A vector goes into the table as sqlite_vec.serialize_float32(vector).
            raise NotImplementedError("store every chunk and its vector")
            self.db.executemany("INSERT INTO readers VALUES (?, ?)", readers(folder, {chunk["source"] for chunk in chunks}))
        return len(chunks)

    def search(self, query, k=5, user=None):
        """The k chunks that are nearest to the query, only from documents that this user may read."""
        # TODO 2: ask the table `vectors` for the k nearest rows and join `chunks` to get id, text and source.
        #         A search looks like this:  WHERE vectors.embedding MATCH ? AND vectors.k = ?  ORDER BY vectors.distance
        #         `distance` is 0 for the same direction. Return score = 1 - distance.
        # TODO 3: add a condition, so that only documents of this user take part in the search:
        #         vectors.rowid IN (SELECT nr FROM chunks WHERE source IN (SELECT source FROM readers WHERE ...))
        #         A row in `readers` with the user "*" is for everybody.
        raise NotImplementedError("search")


def readers(folder, sources):
    """Who may read which document: rows of (source, user). "*" means everybody.

    The rules are in access.json, for example {"handbook/": ["*"], "salaries/": ["anna"]}.
    Without this file, everybody may read everything. With it, a document without a rule is closed.
    """
    file = Path(folder) / "access.json"
    rules = json.loads(file.read_text(encoding="utf-8")) if file.exists() else {"": ["*"]}
    return [(source, user) for source in sources for start, users in rules.items() if source.startswith(start) for user in users]
