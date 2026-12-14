#!/usr/bin/env python3
"""
End-to-End Automated Verification Suite for the 2027 Senior iOS Curriculum
Verifies:
1. Idempotent rebuild from scripts/build_curriculum_2027.py
2. Zero unknown/corrupted HTML tags across all 81 HTML files
3. Zero broken local file links or #fragment anchors
4. Intact 71-lesson Prev/Next navigation chain
5. Exact match between <textarea> starter, practice.swift, and <details> reference solution
6. 3/3 matching Hint buttons & Hint items in every lesson
7. 142/142 quizzes with 4 options, exact equal word counts, matching Option [A-D] reasons, and ~25% A/B/C/D balance
8. 71/71 Reference Solutions pass `swift -swift-version 6` (exit code 0)
9. 71/71 Starter Codes fail `swift -swift-version 6` (exit code != 0; zero spoilers)
10. Live HTTP smoke test against `serve.py` POST /api/run
"""

import concurrent.futures
import glob
import html as html_lib
import json
import os
import re
import socket
import subprocess
import sys
import tempfile
import time
import urllib.request
from html.parser import HTMLParser

WORKSPACE_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SCRIPTS_DIR = os.path.dirname(os.path.abspath(__file__))
LEGACY_DIR = os.path.join(SCRIPTS_DIR, "legacy_data")

sys.path = [SCRIPTS_DIR, LEGACY_DIR, WORKSPACE_ROOT] + [
    p for p in sys.path if p not in (SCRIPTS_DIR, LEGACY_DIR, WORKSPACE_ROOT)
]

from build_curriculum_2027 import build_ordered_lessons, main as rebuild_all

STANDARD_TAGS = {
    "html", "head", "meta", "title", "link", "script", "style", "body", "header",
    "div", "span", "h1", "h2", "h3", "h4", "h5", "h6", "p", "a", "section", "table",
    "thead", "tbody", "tr", "th", "td", "code", "pre", "strong", "em", "b", "i",
    "ul", "ol", "li", "button", "input", "textarea", "details", "summary", "footer",
    "br", "hr", "nav", "main", "article", "aside", "label", "select", "option",
    "svg", "path", "rect", "circle", "line", "g", "text", "defs", "marker", "polygon",
    "polyline", "sup", "sub", "kbd", "small", "blockquote"
}


class FullHTMLInspector(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.unknown_tags = []
        self.links = []
        self.ids = set()
        self.in_ta = False
        self.in_sol_details = False
        self.in_sol_code = False
        self.ta_chunks = []
        self.sol_chunks = []

    def handle_starttag(self, tag, attrs):
        t = tag.lower()
        if t not in STANDARD_TAGS:
            self.unknown_tags.append((self.getpos(), tag))
        d = dict(attrs)
        if "id" in d and d["id"]:
            self.ids.add(d["id"])
        for attr in ("href", "src"):
            if attr in d and d[attr]:
                self.links.append((self.getpos(), d[attr]))
        if t == "textarea" and "code-editor" in d.get("class", ""):
            self.in_ta = True
        elif t == "details" and "solution-details" in d.get("class", ""):
            self.in_sol_details = True
        elif self.in_sol_details and t == "code" and not self.sol_chunks:
            self.in_sol_code = True

    def handle_endtag(self, tag):
        t = tag.lower()
        if t == "textarea" and self.in_ta:
            self.in_ta = False
        elif t == "code" and self.in_sol_code:
            self.in_sol_code = False
        elif t == "details" and self.in_sol_details:
            self.in_sol_details = False

    def handle_data(self, data):
        if self.in_ta:
            self.ta_chunks.append(data)
        if self.in_sol_code:
            self.sol_chunks.append(data)


def run_swift_v6(code: str) -> tuple[int, str]:
    with tempfile.NamedTemporaryFile("w", suffix=".swift", delete=False, encoding="utf-8") as f:
        f.write(code)
        path = f.name
    try:
        res = subprocess.run(
            ["swift", "-swift-version", "6", "-module-cache-path", "/tmp/clang-module-cache", path],
            capture_output=True,
            text=True,
            timeout=30,
        )
        return res.returncode, (res.stdout or "") + (res.stderr or "")
    except subprocess.TimeoutExpired:
        return -1, "TIMEOUT"
    finally:
        if os.path.exists(path):
            os.remove(path)


def verify_all() -> None:
    print("1️⃣  Testing idempotent curriculum rebuild...")
    rebuild_all()
    ordered = build_ordered_lessons()
    assert len(ordered) == 71, f"Expected 71 units, got {len(ordered)}"

    html_files = (
        [os.path.join(WORKSPACE_ROOT, "index.html")]
        + sorted(glob.glob(os.path.join(WORKSPACE_ROOT, "lessons/*.html")))
        + sorted(glob.glob(os.path.join(WORKSPACE_ROOT, "reference/*.html")))
    )
    assert len(html_files) == 81, f"Expected 81 HTML files, found {len(html_files)}"

    print("2️⃣  Inspecting all 81 HTML files for tag escaping, links, anchors & code integrity...")
    parsed_by_path: dict[str, FullHTMLInspector] = {}
    for fpath in html_files:
        with open(fpath, "r", encoding="utf-8") as f:
            raw = f.read()
        ins = FullHTMLInspector()
        ins.feed(raw)
        if ins.unknown_tags:
            raise AssertionError(f"Unknown HTML tags in {fpath}: {ins.unknown_tags}")
        parsed_by_path[os.path.normpath(fpath)] = ins

    # Verify links + #fragment anchors
    for fpath, ins in parsed_by_path.items():
        for pos, url in ins.links:
            if url.startswith(("http://", "https://", "javascript:", "mailto:")):
                continue
            if url.startswith("#"):
                frag = url[1:]
                if frag and frag not in ins.ids:
                    raise AssertionError(f"Missing anchor #{frag} in {fpath}:{pos[0]}")
                continue
            parts = url.split("#", 1)
            clean_rel = parts[0].split("?")[0]
            target = os.path.normpath(os.path.join(os.path.dirname(fpath), clean_rel))
            if not os.path.exists(target):
                raise AssertionError(f"Broken local link in {fpath}:{pos[0]} -> {url} ({target})")
            if len(parts) == 2 and parts[1]:
                frag = parts[1]
                if target in parsed_by_path and frag not in parsed_by_path[target].ids:
                    raise AssertionError(f"Missing anchor #{frag} on target {target} linked from {fpath}")

    print("3️⃣  Auditing Prev/Next chain, hints, code sync & 142 quizzes...")
    dist = {0: 0, 1: 0, 2: 0, 3: 0}
    longest_is_corr = 0
    total_quizzes = 0

    for idx, lesson in enumerate(ordered):
        lpath = os.path.normpath(os.path.join(WORKSPACE_ROOT, "lessons", f"{lesson['slug']}.html"))
        with open(lpath, "r", encoding="utf-8") as f:
            lc = f.read()
        ins = parsed_by_path[lpath]

        # Starter & Solution sync
        ta_code = "".join(ins.ta_chunks).strip()
        sol_code = "".join(ins.sol_chunks).strip()
        ex_disk_path = os.path.join(WORKSPACE_ROOT, "exercises", lesson["slug"], "practice.swift")
        with open(ex_disk_path, "r", encoding="utf-8") as ef:
            disk_code = ef.read().strip()

        assert ta_code == lesson["exercise"]["starter_code"].strip(), f"Textarea mismatch in {lesson['slug']}"
        assert disk_code == lesson["exercise"]["starter_code"].strip(), f"Disk starter mismatch in {lesson['slug']}"
        assert sol_code == lesson["exercise"]["solution_code"].strip(), f"Solution HTML mismatch in {lesson['slug']}"

        # Hint buttons == Hint items == 3
        hint_btns = len(re.findall(r'class="hint-btn"', lc))
        hint_items = len(re.findall(r'class="hint-item\b', lc))
        assert hint_btns == 3 and hint_items == 3, f"Hint mismatch in {lesson['slug']}: {hint_btns} vs {hint_items}"

        # Prev / Next chain
        navs = re.findall(r'<a href="([^"]+)" class="nav-btn">([^<]+)</a>', lc)
        assert len(navs) == 2, f"Expected 2 nav links in {lesson['slug']}"
        exp_prev = "../index.html" if idx == 0 else f"./{ordered[idx - 1]['slug']}.html"
        exp_next = "../index.html" if idx == len(ordered) - 1 else f"./{ordered[idx + 1]['slug']}.html"
        assert navs[0][0] == exp_prev and navs[1][0] == exp_next, f"Nav chain broken in {lesson['slug']}: {navs}"

        # Quizzes check
        widgets = re.findall(
            r'<div class="quiz-widget" id="([^"]+)" data-correct="(\d+)">(.*?)<div class="quiz-feedback">',
            lc,
            re.DOTALL,
        )
        assert len(widgets) == 2, f"Expected 2 quizzes in {lesson['slug']}"
        for qid, corr_s, body in widgets:
            total_quizzes += 1
            corr = int(corr_s)
            dist[corr] += 1
            btns = re.findall(r'<button class="quiz-btn" data-reason="([^"]*)">(.*?)</button>', body, re.DOTALL)
            assert len(btns) == 4, f"Expected 4 buttons in {qid}, found {len(btns)}"
            texts = [re.sub(r"^[A-D]\.\s*", "", html_lib.unescape(t)).strip() for _, t in btns]
            wcs = [len(t.split()) for t in texts]
            assert len(set(wcs)) == 1, f"Unequal word counts in {qid}: {wcs} -> {texts}"
            ccs = [len(t) for t in texts]
            if ccs[corr] == max(ccs) and ccs.count(max(ccs)) == 1:
                longest_is_corr += 1
            for b_idx, (reason_raw, _) in enumerate(btns):
                reason_txt = html_lib.unescape(reason_raw)
                m = re.match(r"^Option\s+([A-D])\b", reason_txt)
                if m:
                    assert m.group(1) == chr(65 + b_idx), f"Mismatched reason letter in {qid}: {reason_txt}"

    print(f"    Quiz count: {total_quizzes} | Answer distribution: {dist} | Longest-is-correct: {longest_is_corr}/{total_quizzes}")
    for k in range(4):
        assert 30 <= dist[k] <= 40, f"Unbalanced quiz answer distribution: {dist}"

    print("4️⃣  Compiling & running all 71 Reference Solutions + 71 Starters under Swift 6 (-swift-version 6)...")
    # Warm module cache once first
    _ = run_swift_v6("import Foundation\n")

    def test_unit(lesson):
        sol_rc, sol_out = run_swift_v6(lesson["exercise"]["solution_code"])
        st_rc, _ = run_swift_v6(lesson["exercise"]["starter_code"])
        return lesson["slug"], sol_rc, sol_out, st_rc

    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
        results = list(pool.map(test_unit, ordered))

    sol_failures = [(s, rc, out) for s, rc, out, _ in results if rc != 0]
    starter_spoilers = [s for s, _, _, st_rc in results if st_rc == 0]

    if sol_failures:
        for s, rc, out in sol_failures:
            print(f"  ❌ SOLUTION FAILED [{s}] (rc={rc}):\n{out[:400]}")
        raise AssertionError(f"{len(sol_failures)} solutions failed Swift 6 verification!")

    if starter_spoilers:
        raise AssertionError(f"Starter codes passed without solving: {starter_spoilers}")

    print("    ✅ 71/71 Reference Solutions passed Swift 6 strict compilation & assertions!")
    print("    ✅ 71/71 Starter Exercises properly fail until solved (0 spoilers)!")

    print("5️⃣  Smoke-testing live serve.py HTTP server & POST /api/run...")
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        port = s.getsockname()[1]

    proc = subprocess.Popen(
        [sys.executable, os.path.join(WORKSPACE_ROOT, "serve.py"), str(port)],
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
    )
    try:
        base_url = f"http://127.0.0.1:{port}"
        ready = False
        for _ in range(25):
            try:
                with urllib.request.urlopen(f"{base_url}/index.html", timeout=2) as resp:
                    if resp.status == 200:
                        ready = True
                        break
            except Exception:
                time.sleep(0.15)
        assert ready, "serve.py did not become ready in time"

        with urllib.request.urlopen(f"{base_url}/lessons/{ordered[0]['slug']}.html", timeout=3) as resp:
            assert resp.status == 200

        payload = json.dumps({"code": ordered[0]["exercise"]["solution_code"]}).encode("utf-8")
        req = urllib.request.Request(
            f"{base_url}/api/run",
            data=payload,
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with urllib.request.urlopen(req, timeout=25) as resp:
            body = json.loads(resp.read().decode("utf-8"))
            assert body["success"] is True and body["exitCode"] == 0, f"serve.py /api/run failed: {body}"
        print("    ✅ Live serve.py GET & POST /api/run Swift 6 execution verified!")
    finally:
        proc.terminate()
        try:
            proc.wait(timeout=3)
        except subprocess.TimeoutExpired:
            proc.kill()

    print("\n🎉 ALL END-TO-END 2027 CURRICULUM VERIFICATION GATES PASSED 100%!")


if __name__ == "__main__":
    verify_all()
