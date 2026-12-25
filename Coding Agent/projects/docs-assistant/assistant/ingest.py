"""Load the handbook into the database:  python -m assistant.ingest"""

from pathlib import Path

from .chunk import read_page, split_page
from .embed import embed_passages
from .store import connect, save_page

DOCS = Path(__file__).resolve().parents[1] / "docs"


def main() -> None:
    db, total = connect(), 0
    names = []
    for path in sorted(DOCS.glob("*.md")):
        chunks = split_page(read_page(path))
        save_page(db, path.name, chunks, embed_passages([f"{c.heading}\n{c.text}" for c in chunks]))
        names.append(path.name)
        total += len(chunks)
    db.execute("DELETE FROM chunks WHERE page <> ALL(%s)", (names,))  # pages that no longer exist
    print(f"{total} chunks from {len(names)} pages")


if __name__ == "__main__":
    main()
