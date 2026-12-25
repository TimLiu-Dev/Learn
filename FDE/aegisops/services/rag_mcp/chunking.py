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
    # TODO M5
    raise NotImplementedError("M5")
