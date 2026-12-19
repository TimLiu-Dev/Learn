#!/usr/bin/env python3
"""Build reference/anki/cs-fundamentals.tsv, an Anki import file.

Cards: every glossary term (reference/glossary.html: term -> definition) and
every recall-card question in lessons/*.html and projects/*.html.
Tags: glossary|recall plus the lesson codes (L20, E01, M4...).
Re-run after editing the glossary or a lesson:  python3 .build/v7/anki.py
"""
import html, re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "reference/anki/cs-fundamentals.tsv"


def clean(fragment):
    """Keep simple inline HTML (code, b, em, sub, sup); drop links and newlines/tabs."""
    s = re.sub(r"</?a\b[^>]*>", "", fragment)
    s = re.sub(r"\s+", " ", s).strip()
    return s


def code_of(path):
    m = re.search(r"<title>([^<·]+)·", path.read_text(encoding="utf-8"))
    return m.group(1).strip() if m else path.stem


def title_of(path):
    m = re.search(r"<title>[^<·]+·\s*([^<]+)</title>", path.read_text(encoding="utf-8"))
    return html.unescape(m.group(1).strip()) if m else path.stem


def glossary_cards():
    g = (ROOT / "reference/glossary.html").read_text(encoding="utf-8")
    for m in re.finditer(r"<tr><td><b>(.*?)</b></td><td>(.*?)</td><td>(.*?)</td></tr>", g):
        term, definition, where = m.groups()
        codes = re.findall(r">([LME]\d+)</a>", where)
        back = clean(definition) + "<br><small>" + " · ".join(codes) + "</small>"
        yield clean(term), back, ["glossary"] + codes


def recall_cards():
    pages = sorted((ROOT / "lessons").glob("*.html")) + sorted((ROOT / "projects").glob("*.html"))
    for p in pages:
        text = p.read_text(encoding="utf-8")
        code, title = code_of(p), title_of(p)
        for block in re.findall(r'<div class="recall">(.*?)</div>', text, re.S):
            for item in re.findall(r"<li>(.*?)</li>", block, re.S):
                back = (f"Answer from memory first, then check against "
                        f"<b>{code} · {html.escape(title)}</b> (its recall card).")
                yield clean(item), back, ["recall", code]


def main():
    cards = list(glossary_cards()) + list(recall_cards())
    OUT.parent.mkdir(parents=True, exist_ok=True)
    lines = ["#separator:tab", "#html:true", "#tags column:3", "#notetype:Basic", "#deck:CS Fundamentals"]
    for front, back, tags in cards:
        assert "\t" not in front + back and "\n" not in front + back
        lines.append(f"{front}\t{back}\t{' '.join(dict.fromkeys(tags))}")
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    g = sum(1 for c in cards if c[2][0] == "glossary")
    print(f"{OUT.relative_to(ROOT)}: {len(cards)} cards ({g} glossary, {len(cards) - g} recall)")


if __name__ == "__main__":
    main()
