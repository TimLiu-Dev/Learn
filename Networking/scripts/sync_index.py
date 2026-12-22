#!/usr/bin/env python3
"""Sync index.html with scripts/lesson-order.txt.

- Adds a row for any lesson in the order that exists on disk but has no row,
  placed after its predecessor's row (same module card).
- Renumbers every row's "Step N" label and aria-label from the order.
- Updates the step-count text. Usage: python3 scripts/sync_index.py
"""
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
order = [l.strip() for l in open(os.path.join(ROOT, "scripts", "lesson-order.txt"))
         if l.strip() and not l.startswith("#")]
path = os.path.join(ROOT, "index.html")
html = open(path, encoding="utf-8").read()


def title(f):
    t = re.search(r"<title>(.*?)</title>", open(os.path.join(ROOT, "lessons", f), encoding="utf-8").read(), re.S).group(1)
    return re.sub(r"^(Step \d+|\d+)\s*·\s*", "", t.strip())


ROW = re.compile(r'<tr data-lesson="(\d{4})">[\s\S]*?</tr>')
for i, f in enumerate(order):
    n = f[:4]
    if f'data-lesson="{n}"' in html or not os.path.exists(os.path.join(ROOT, "lessons", f)):
        continue
    prev = order[i - 1][:4]
    m = re.search(rf'<tr data-lesson="{prev}">[\s\S]*?</tr>', html)
    row = (f'\n          <tr data-lesson="{n}"><td class="done"><input type="checkbox"></td><td class="num">Step ?</td>'
           f'<td><a href="lessons/{f}">{title(f)}</a> <span class="badge prod">✦ new</span></td></tr>')
    html = html[:m.end()] + row + html[m.end():]
    print("added row for", f)

pos = {f[:4]: i + 1 for i, f in enumerate(order)}


def renumber(m):
    n = m.group(1)
    s = m.group(0)
    s = re.sub(r'<td class="num">Step [^<]*</td>', f'<td class="num">Step {pos[n]}</td>', s)
    s = re.sub(r'<input type="checkbox"[^>]*>', f'<input type="checkbox" aria-label="Step {pos[n]} done">', s)
    return s


html = ROW.sub(renumber, html)
total, p1 = len(order), 41
html = re.sub(r'data-filter="all">All Steps \(\d+\)', f'data-filter="all">All Steps ({total})', html)
html = re.sub(r'data-filter="part2">Part 2 · Senior Network Eng \(\d+\)', f'data-filter="part2">Part 2 · Senior Network Eng ({total - p1})', html)
html = re.sub(r'<span class="stat-val">\d+</span><span class="stat-lbl">Steps: 41 in Part 1, \d+ in Part 2</span>',
              f'<span class="stat-val">{total}</span><span class="stat-lbl">Steps: 41 in Part 1, {total - p1} in Part 2</span>', html)
html = re.sub(r"0 / \d+ steps done", f"0 / {total} steps done", html)
html = re.sub(r"\(Steps 42–\d+, incl\. Capstone 2\)", f"(Steps 42–{total}, incl. Capstone 2)", html)
open(path, "w", encoding="utf-8").write(html)
rows = re.findall(r'<tr data-lesson="(\d{4})">', html)
seq = [r for r in sorted(rows, key=lambda r: pos.get(r, 999))]
print(f"{len(rows)} rows; order matches file: {rows == seq}")
