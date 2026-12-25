"""M5: cut a Markdown document into pieces that still make sense alone."""

from __future__ import annotations

import re
from dataclasses import dataclass


@dataclass(frozen=True)
class Chunk:
    chunk_id: str
    section: str
    body: str


def chunk_markdown(doc_id: str, title: str, markdown: str, max_chars: int = 900) -> list[Chunk]:
    """Split on headings, then on blank lines when a section is longer than max_chars.

    - section is the path "Title > Heading > Subheading". It is searched with the body, so a chunk that only
      says "4 hours" can still be found by its heading.
    - Never cut inside a block (text between blank lines). A Markdown table is one block, so its header row
      stays with its data. One block may be longer than max_chars.
    - chunk_id is "<doc_id>#1", "<doc_id>#2", ... in reading order. Skip sections without text.
    """
    # >>> your part: M5
    chunks: list[Chunk] = []
    path = [(0, title)]  # (heading level, text), outermost first
    blocks: list[str] = []

    def flush() -> None:
        nonlocal blocks
        body = ""
        for block in [*blocks, None]:
            if block is None or (body and len(body) + 2 + len(block) > max_chars):
                if body:
                    chunks.append(
                        Chunk(f"{doc_id}#{len(chunks) + 1}", " > ".join(text for _, text in path), body)
                    )
                body = ""
            if block is not None:
                body = f"{body}\n\n{block}" if body else block
        blocks = []

    for block in re.split(r"\n\s*\n", markdown.strip()):
        lines = block.strip().splitlines()
        while lines and (heading := re.match(r"(#{1,6})\s+(.+)", lines[0])):
            flush()
            level = len(heading[1])
            path = [entry for entry in path if entry[0] < level] + [(level, heading[2].strip())]
            lines.pop(0)
        if lines:
            blocks.append("\n".join(lines))
    flush()
    return chunks
    # <<< end
