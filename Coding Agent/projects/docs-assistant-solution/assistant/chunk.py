"""Milestone 1: from pages to chunks."""

from dataclasses import dataclass
from pathlib import Path

import re


@dataclass(frozen=True)
class Page:
    name: str
    title: str
    updated: str
    groups: tuple[str, ...]
    status: str
    body: str


@dataclass(frozen=True)
class Chunk:
    id: str  # "release-process.md#2"
    page: str
    heading: str  # "Release process > Staged rollout"
    text: str
    updated: str
    groups: tuple[str, ...]
    status: str


def read_page(path: Path) -> Page:
    """Read a page and the settings between its two --- lines."""
    _, settings, body = path.read_text(encoding="utf-8").split("---\n", 2)
    values = dict(line.split(": ", 1) for line in settings.strip().splitlines())
    groups = tuple(g.strip() for g in values["groups"].split(","))
    return Page(path.name, values["title"], values["updated"], groups, values["status"], body.strip())


def split_page(page: Page, max_words: int = 120) -> list[Chunk]:
    """Split a page into chunks.

    1. A line that starts with "## " begins a new section. The heading of a chunk is "Page title > Section".
       Text before the first section has only the page title.
    2. A section with more than max_words words is split between sentences. Never lose or repeat a word.
       Put as many whole sentences into a chunk as fit. A single sentence that is longer than max_words stays in one piece.
    3. HTML comments (<!-- ... -->) are removed first: readers cannot see them, so the model should not either.
    4. In a chunk, all words are separated by exactly one space, also where a comment or a line break was:
       " ".join(text.split()). (The pages of the handbook contain no code blocks, so you do not need that rule of the lab.)
    5. ids count from 0: "name.md#0", "name.md#1". Sections without text give no chunk.
    """
    # >>> your part: split_page
    body = re.sub(r"<!--.*?-->", "", page.body, flags=re.S)
    sections: list[tuple[str, list[str]]] = [(page.title, [])]
    for line in body.splitlines():
        if line.startswith("## "):
            sections.append((f"{page.title} > {line[3:].strip()}", []))
        else:
            sections[-1][1].append(line)

    chunks: list[Chunk] = []

    def add(heading: str, text: str) -> None:
        chunks.append(Chunk(f"{page.name}#{len(chunks)}", page.name, heading, text, page.updated, page.groups, page.status))

    for heading, lines in sections:
        text = " ".join(" ".join(lines).split())
        if not text:
            continue
        current: list[str] = []
        for sentence in re.split(r"(?<=[.!?])\s+", text):
            words = sentence.split()
            if current and len(current) + len(words) > max_words:
                add(heading, " ".join(current))
                current = []
            current += words
        add(heading, " ".join(current))
    return chunks
    # <<< end
