"""Cut Markdown files into chunks at their headings.

    python3.11 chunks.py ../../research        show the chunks of a folder
"""
import re
import sys
from pathlib import Path


def sections(text):
    """Yield (path, body) for every heading, for example ("Guide > Install", "Run this ...")."""
    path, body, in_code = [], [], False
    for line in text.splitlines():
        if line.startswith("```"):
            in_code = not in_code
        heading = None if in_code else re.match(r"(#{1,6})\s+(.+)", line)
        if heading:
            yield " > ".join(path), "\n".join(body).strip()
            level = len(heading[1])
            path, body = path[: level - 1] + [heading[2].strip()], []
        else:
            body.append(line)
    yield " > ".join(path), "\n".join(body).strip()


def pack(body, max_chars):
    """Fill pieces up to max_chars with whole lines. A table that is cut gets its header again."""
    pieces, piece, header = [], [], []
    lines = body.splitlines()
    for number, line in enumerate(lines):
        if line.startswith("|") and number + 1 < len(lines) and re.match(r"\|[\s:|-]+$", lines[number + 1]):
            header = [line, lines[number + 1]]
        elif not line.startswith("|"):
            header = []
        if piece and sum(len(x) + 1 for x in piece) + len(line) > max_chars:
            pieces.append("\n".join(piece).strip())
            piece = [] if line in header else list(header)
        piece.append(line)
    pieces.append("\n".join(piece).strip())
    return [p for p in pieces if p]


def chunk_markdown(text, max_chars=1200):
    """List of chunk texts. Each one starts with the headings above it, so it makes sense alone."""
    return [f"{path}\n\n{piece}".strip() for path, body in sections(text) for piece in pack(body, max_chars)]


def read_folder(folder, max_chars=1200):
    """List of {"id", "source", "text"} for every .md and .txt file. The id is a file name and a number."""
    folder = Path(folder)
    files = sorted(p for p in folder.rglob("*") if p.suffix in (".md", ".txt"))
    found = []
    for file in files:
        source = file.relative_to(folder).as_posix()
        for number, text in enumerate(chunk_markdown(file.read_text(encoding="utf-8"), max_chars), 1):
            found.append({"id": f"{source}#{number}", "source": source, "text": text})
    return found


if __name__ == "__main__":
    chunks = read_folder(sys.argv[1])
    for chunk in chunks:
        print(f"--- {chunk['id']}  ({len(chunk['text'])} characters)\n{chunk['text'][:200]}\n")
    print(f"{len(chunks)} chunks, longest {max(len(c['text']) for c in chunks)} characters")
