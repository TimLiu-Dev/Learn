#!/usr/bin/env python3
"""Regenerate every lesson's prev/next <nav class="lesson-nav"> from scripts/lesson-order.txt.

Labels come from each lesson's <title> ("Step N · Title"). Lessons not yet written are skipped
(their neighbours link past them). Usage: python3 scripts/build_nav.py
"""
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LESSONS = os.path.join(ROOT, "lessons")
order = [l.strip() for l in open(os.path.join(ROOT, "scripts", "lesson-order.txt"))
         if l.strip() and not l.startswith("#")]
present = [f for f in order if os.path.exists(os.path.join(LESSONS, f))]
step = {f: order.index(f) + 1 for f in order}


def title(f):
    html = open(os.path.join(LESSONS, f), encoding="utf-8").read()
    t = re.search(r"<title>(.*?)</title>", html, re.S).group(1).strip()
    t = re.sub(r"^(Step \d+|Session \d+:?|\d+)\s*·\s*", "", t)
    return t.replace(" — Computer Networking", "")


labels = {f: f"Step {step[f]} · {title(f)}" for f in present}
changed = 0
for i, f in enumerate(present):
    path = os.path.join(LESSONS, f)
    html = open(path, encoding="utf-8").read()
    if i == 0:
        prev = '<a class="prev" href="../index.html"><small>Course home</small>All steps</a>'
    else:
        p = present[i - 1]
        prev = f'<a class="prev" href="{p}"><small>&larr; Previous</small>{labels[p]}</a>'
    if i == len(present) - 1:
        nxt = '<a class="next" href="../index.html"><small>Finished!</small>Back to course home</a>'
    else:
        n = present[i + 1]
        hint = "Next (start Part 2) &rarr;" if step[n] == 42 else "Next &rarr;"
        nxt = f'<a class="next" href="{n}"><small>{hint}</small>{labels[n]}</a>'
    nav = f'<nav class="lesson-nav">\n  {prev}\n  {nxt}\n</nav>'
    new, count = re.subn(r'<nav class="lesson-nav">[\s\S]*?</nav>', nav, html, count=1)
    if count == 0:
        print(f"WARNING: no lesson-nav in {f}")
        continue
    if new != html:
        open(path, "w", encoding="utf-8").write(new)
        changed += 1
missing = [f for f in order if f not in present]
print(f"{len(present)} lessons in order, {changed} navs updated" + (f"; not yet written: {missing}" if missing else ""))
