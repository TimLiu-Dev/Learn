"""Turn a folder with HTML pages into text files that the agents can read. Use it for milestone 7 if you have no documents of your own.

    python tools/html_to_docs.py "/Users/YOU/Documents/Learns/Local LLM/lessons" my-docs

Scripts, styles and tags are removed. A long page becomes several files, because one file may have only 20,000 characters.
"""
import argparse
import re
from html.parser import HTMLParser
from pathlib import Path

LIMIT = 18_000


class Text(HTMLParser):
    BLOCKS = {"title", "p", "li", "tr", "h1", "h2", "h3", "pre", "figcaption", "summary"}

    def __init__(self):
        super().__init__()
        self.parts, self.hidden = [], 0

    def handle_starttag(self, tag, _):
        self.hidden += tag in ("script", "style")
        if tag in self.BLOCKS:
            self.parts.append("\n\n" + "#" * int(tag[1]) + " " if re.fullmatch(r"h[1-3]", tag) else "\n")
        elif tag in ("td", "th"):
            self.parts.append(" | ")

    def handle_endtag(self, tag):
        self.hidden -= tag in ("script", "style")

    def handle_data(self, data):
        if not self.hidden:
            self.parts.append(data)


def to_text(html):
    parser = Text()
    parser.feed(html)
    text = re.sub(r"[ \t]+", " ", "".join(parser.parts))
    return re.sub(r"\n\s*\n", "\n\n", text).strip() + "\n"


def pieces(text, limit=LIMIT):
    """Cut at paragraphs, so that no piece is longer than the limit."""
    found = [""]
    for paragraph in re.split(r"(?<=\n)\n", text):
        for start in range(0, len(paragraph), limit - 1):  # a single paragraph can be too long
            part = paragraph[start:start + limit - 1]
            if len(found[-1]) + len(part) + 1 > limit:
                found.append("")
            found[-1] += part + "\n"
    return [piece for piece in found if piece.strip()]


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("source", type=Path)
    parser.add_argument("target", type=Path, help="a new folder")
    a = parser.parse_args()
    a.target.mkdir(parents=True)  # stops if it exists: nothing is overwritten
    size = count = 0
    for page in sorted(a.source.glob("*.html")):
        parts = pieces(to_text(page.read_text(encoding="utf-8")))
        for number, part in enumerate(parts, 1):
            name = f"{page.stem}{f'-part{number}' if len(parts) > 1 else ''}.md"
            (a.target / name).write_text(part, encoding="utf-8")
            size, count = size + len(part), count + 1
    print(f"{count} files, {size / 1000:.0f} KB of text, about {size / 4000:.0f},000 tokens")
