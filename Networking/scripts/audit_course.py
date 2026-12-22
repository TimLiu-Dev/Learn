"""Mechanical course audit: local links, required lesson parts, hints JSON, quiz integrity.
Usage: python3 scripts/audit_course.py"""

import glob, os, re, sys, collections
from html.parser import HTMLParser

ROOT = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LESSONS = sorted(glob.glob(os.path.join(ROOT, "lessons", "*.html")))
REFS = sorted(glob.glob(os.path.join(ROOT, "reference", "*.html")))
issues = collections.defaultdict(list)


def strip(s):
    return re.sub(r"\s+", " ", re.sub(r"<[^>]+>", "", s)).strip()


class Q(HTMLParser):
    """Collect quiz questions: data-answer, options (text, data-why)."""
    def __init__(self):
        super().__init__(); self.qs = []; self.cur = None; self.in_li = 0; self.li_text = ""; self.li_why = None; self.in_opts = False; self.depth_li = 0
    def handle_starttag(self, tag, attrs):
        a = dict(attrs)
        cls = (a.get("class") or "").split()
        if tag == "div" and "q" in cls and "data-answer" in a:
            self.cur = {"answer": a["data-answer"], "opts": []}; self.qs.append(self.cur)
        elif tag == "ol" and "options" in cls and self.cur is not None:
            self.in_opts = True
        elif tag == "li" and self.in_opts:
            self.depth_li += 1
            if self.depth_li == 1:
                self.li_text = ""; self.li_why = a.get("data-why")
    def handle_endtag(self, tag):
        if tag == "li" and self.in_opts and self.depth_li:
            self.depth_li -= 1
            if self.depth_li == 0:
                self.cur["opts"].append((re.sub(r"\s+", " ", self.li_text).strip(), self.li_why))
        elif tag == "ol" and self.in_opts:
            self.in_opts = False
    def handle_data(self, d):
        if self.in_opts and self.depth_li:
            self.li_text += d


all_answer_pos = collections.Counter()
longest_is_answer = 0; total_q = 0
nav = {}
for path in LESSONS + REFS + [os.path.join(ROOT, "index.html")]:
    name = os.path.relpath(path, ROOT)
    html = open(path, encoding="utf-8").read()
    # local links / assets
    for m in re.finditer(r'(?:href|src)="([^"#:]+)(#[^"]*)?"', re.sub(r"<script>[\s\S]*?</script>", "", html)):
        target = os.path.normpath(os.path.join(os.path.dirname(path), m.group(1)))
        if not os.path.exists(target):
            issues[name].append(f"broken local link: {m.group(1)}")
    if "lessons/" not in name:
        continue
    text = strip(html)
    # required lesson parts
    if not re.search(r"primary source|read next|recommended (reading|source)|go deeper", text, re.I):
        issues[name].append("no explicit primary-source recommendation found")
    if not re.search(r"ask (your|the) (teacher|agent|claude)|follow-?up question|ask claude|bring .* to chat", text, re.I):
        issues[name].append("no 'ask follow-up questions' reminder found")
    if "$" in re.sub(r"<(script|code|pre)[\s\S]*?</\1>", "", html) and re.search(r"\$[^$\s\d][^$]{0,60}\$|\\\$", re.sub(r"<(script|code|pre)[\s\S]*?</\1>", "", html)):
        issues[name].append("possible raw $...$ math leakage")
    if re.search(r"`[^`<>]{1,40}`", re.sub(r"<(script|pre)[\s\S]*?</\1>", "", html)):
        issues[name].append("possible raw markdown backticks in HTML")
    # nav
    navm = re.search(r'<nav class="lesson-nav">([\s\S]*?)</nav>', html)
    if navm:
        links = re.findall(r'href="([^"]+\.html)"[^>]*>([\s\S]*?)</a>', navm.group(1))
        nav[os.path.basename(path)] = [l for l, _ in links if "index.html" not in l]
    else:
        issues[name].append("no lesson-nav")
    # hints JSON must parse or the Hint button silently does nothing
    import json
    for hm in re.finditer(r'class="hints-data">([\s\S]*?)</script>', html):
        try: json.loads(hm.group(1))
        except Exception as e: issues[name].append(f"hints-data JSON invalid: {e}")
    # quizzes
    p = Q(); p.feed(html)
    for qi, q in enumerate(p.qs, 1):
        try:
            ans = int(q["answer"])
        except ValueError:
            issues[name].append(f"Q{qi}: non-integer data-answer {q['answer']}"); continue
        opts = q["opts"]
        if not opts:
            issues[name].append(f"Q{qi}: no options parsed"); continue
        if ans >= len(opts):
            issues[name].append(f"Q{qi}: data-answer {ans} out of range ({len(opts)} opts)"); continue
        total_q += 1
        all_answer_pos[ans] += 1
        lens = [len(t) for t, _ in opts]
        if lens[ans] == max(lens) and lens.count(max(lens)) == 1 and max(lens) > 1.3 * sorted(lens)[-2]:
            longest_is_answer += 1
            issues[name].append(f"Q{qi}: correct option is clearly the longest ({lens})")
        whys = [w or "" for _, w in opts]
        if whys[ans] and re.match(r"\s*(incorrect|wrong|not quite)", whys[ans], re.I):
            issues[name].append(f"Q{qi}: correct option's data-why reads as wrong: {whys[ans][:70]}")
        for i, w in enumerate(whys):
            if i != ans and re.match(r"\s*correct\b", w, re.I):
                issues[name].append(f"Q{qi}: distractor {i} data-why says Correct: {w[:70]}")

# nav chain consistency: build sequence from 'next' links

for name in sorted(issues):
    print(f"\n## {name}")
    for i in issues[name]:
        print("  -", i)
print(f"\nTotal quiz questions: {total_q}; answer position distribution: {dict(sorted(all_answer_pos.items()))}; clearly-longest-is-correct: {longest_is_answer}")
