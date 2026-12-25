"""Blind A/B test: which of two settings do people prefer?

  python tools/blind_ab.py make outputs/a outputs/b test.html     # pairs files with the same name
  python tools/blind_ab.py score votes.json

Open test.html, click the better picture in each pair, and save votes.json at the end.
Sides are shuffled, so the voter can't tell which setting made which picture.
"""
import argparse
import base64
import html
import json
import math
import mimetypes
import random
from pathlib import Path

PAGE = """<!doctype html><meta charset="utf-8"><title>Which is better?</title>
<style>body{font:18px system-ui;text-align:center;background:#111;color:#eee}img{height:75vh;max-width:46vw;object-fit:contain;cursor:pointer;margin:1vw}</style>
<h2 id="q"></h2><div id="p"></div><script>
const question=__Q__,pairs=__P__,votes=[];
function show(){const i=votes.length;if(i==pairs.length){done();return}
 q.textContent=(i+1)+" / "+pairs.length+": "+question;p.innerHTML="";
 pairs[i].forEach(([side,src])=>{const m=new Image();m.src=src;m.onclick=()=>{votes.push(side);show()};p.append(m)})}
function done(){q.textContent="Finished. Thank you!";const a=document.createElement("a");a.textContent="Save votes.json";a.style.color="#8cf";
 a.download="votes.json";a.href=URL.createObjectURL(new Blob([JSON.stringify(votes)]));p.replaceChildren(a)}
const q=document.getElementById("q"),p=document.getElementById("p");show()</script>"""


def wilson(wins, n, z=1.96):
    """95% range for a win rate. Behaves well with few votes."""
    c, d = wins / n + z * z / (2 * n), 1 + z * z / n
    r = z * math.sqrt(wins / n * (1 - wins / n) / n + z * z / (4 * n * n))
    return (c - r) / d, (c + r) / d


def uri(path):
    return f"data:{mimetypes.guess_type(path)[0]};base64," + base64.b64encode(path.read_bytes()).decode()


def make(a):
    names = sorted({p.name for p in a.a.iterdir()} & {p.name for p in a.b.iterdir()})
    names = [n for n in names if (mimetypes.guess_type(n)[0] or "").startswith("image/")]
    if not names:
        raise SystemExit("No pictures with the same file name in both folders.")
    random.shuffle(names)
    pairs = [random.sample([["a", uri(a.a / n)], ["b", uri(a.b / n)]], 2) for n in names]
    question = json.dumps(html.escape(a.question)).replace("</", "<\\/")
    a.out.write_text(PAGE.replace("__Q__", question).replace("__P__", json.dumps(pairs)))
    print(len(names), "pairs ->", a.out)


def score(a):
    votes = [v for f in a.votes for v in json.loads(f.read_text())]
    n, wins = len(votes), votes.count("a")
    lo, hi = wilson(wins, n)
    print(f"A won {wins} of {n} ({wins / n:.0%}). Likely range: {lo:.0%} to {hi:.0%}")
    print("A is better." if lo > 0.5 else "B is better." if hi < 0.5 else "No clear winner yet: get more votes or call it a tie.")


def main():
    ap = argparse.ArgumentParser()
    sub = ap.add_subparsers(required=True)
    m = sub.add_parser("make")
    m.add_argument("a", type=Path)
    m.add_argument("b", type=Path)
    m.add_argument("out", type=Path)
    m.add_argument("--question", default="Which looks more like a real, good photo?")
    m.set_defaults(run=make)
    s = sub.add_parser("score")
    s.add_argument("votes", type=Path, nargs="+")
    s.set_defaults(run=score)
    a = ap.parse_args()
    a.run(a)


if __name__ == "__main__":
    main()
