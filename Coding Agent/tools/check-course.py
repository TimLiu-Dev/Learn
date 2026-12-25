#!/usr/bin/env python3
"""Checks every lesson: labs, quizzes, links and the course map.

  python3.11 tools/check-course.py          all lessons
  python3.11 tools/check-course.py 0007     one lesson
"""

import json
import re
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RUNNER = re.search(r"const RUNNER = `\n(.*?)`;", (ROOT / "assets/course.js").read_text(), re.S)[1]
COURSE = json.loads(re.sub(r"(?m)^\s*//.*$|(?<=[{,])\s*(\w+):(?=\s)", lambda m: f' "{m[1]}":' if m[1] else "",
                           (ROOT / "assets/course-map.js").read_text().split("window.COURSE = ")[1].rstrip().rstrip(";")))


def run_lab(code: str, tests: str) -> list[dict]:
    script = f"SOURCE = {code!r}\nTESTS = {tests!r}\n" + RUNNER.replace("json.dumps(await run_lab(SOURCE, TESTS))", "import sys; sys.stdout.write(json.dumps(asyncio.run(run_lab(SOURCE, TESTS))))")
    done = subprocess.run([sys.executable, "-I", "-c", script], capture_output=True, text=True, timeout=20)
    return json.loads(done.stdout)["results"] if done.returncode == 0 else [{"name": "runner", "error": done.stderr[-300:]}]


def check_lesson(lesson: str) -> tuple[list[str], int, int, int]:
    info, problems, longest = COURSE["lessons"][lesson], [], 0
    path = ROOT / "lessons" / info["file"]
    if not path.exists():
        return [f"{lesson}: file is missing"], 0, 0, 0
    html = path.read_text()
    say = lambda text: problems.append(f"{lesson}: {text}")
    if f'data-lesson="{lesson}"' not in html:
        say("body has no matching data-lesson")
    if re.sub(r"\s+", " ", re.search(r"<h1>(.*?)</h1>", html, re.S)[1]).strip() != info["title"]:
        say("h1 differs from the title in the course map")
    for need in ['class="lead"', 'class="win"', 'class="source"', 'class="practice"', 'class="quiz"', "data-ask="]:
        if need not in html:
            say(f"{need} is missing")

    labs = re.findall(r'<section class="lab" id="([^"]+)">(.*?)</section>', html, re.S)
    if len(labs) != html.count('class="lab"'):
        say("a lab section is malformed")
    if not labs and not info.get("project"):
        say("no lab")
    for name, body in labs:
        part = {k: re.search(rf'<script type="text/x-python" class="{k}">\n?(.*?)</script>', body, re.S) for k in ("starter", "solution", "tests")}
        if not all(part.values()):
            say(f"{name} needs starter, solution and tests")
            continue
        if len(re.findall(r"<li>", body.split('class="hints"')[-1])) < 2:
            say(f"{name} needs at least 2 hints")
        solved = run_lab(part["solution"][1], part["tests"][1])
        if len(solved) < 3:
            say(f"{name} has {len(solved)} check(s), needs 3")
        problems.extend(f"{lesson}: {name} answer fails '{r['name']}': {r['error']}" for r in solved if r["error"])
        if all(r["error"] is None for r in run_lab(part["starter"][1], part["tests"][1])):
            say(f"{name} starter already passes")

    quiz = re.search(r'<section class="quiz">\s*<script type="application/json">(.*?)</script>', html, re.S)
    questions = json.loads(quiz[1]) if quiz else []
    if len(questions) < 3:
        say(f"{len(questions)} questions, needs 3")
    for number, q in enumerate(questions, 1):
        words, chars = [len(o.split()) for o in q["options"]], [len(o) for o in q["options"]]
        if len(q["options"]) != 4 or len(q["why"]) != 4 or q["answer"] not in range(4):
            say(f"question {number} needs 4 options, 4 reasons and a valid answer")
        if len(set(words)) > 1:
            say(f"question {number} word counts {words}")
        if max(chars) - min(chars) > 16:
            say(f"question {number} lengths {chars}")
        longest += chars[q["answer"]] == max(chars)
        if re.search(r"\b(option|answer|choice) [A-D]\b", " ".join(q["why"])):
            say(f"question {number} names an option by letter, but options are shuffled")
    return problems, len(labs), len(questions), longest


def check_links() -> list[str]:
    problems = []
    for page in [*ROOT.glob("lessons/*.html"), *ROOT.glob("reference/*.html"), ROOT / "master-plan.html", ROOT / "index.html"]:
        html = re.sub(r"<script(?![^>]*src).*?</script>", "", page.read_text(), flags=re.S)
        for url in re.findall(r'(?:href|src)="([^"]+)"', html):
            if re.match(r"https?:|mailto:|data:", url):
                continue
            target, _, anchor = url.partition("#")
            file = (page.parent / target).resolve() if target else page
            if not file.exists():
                problems.append(f"{page.name}: broken link {url}")
            elif anchor and file.suffix == ".html" and f'id="{anchor}"' not in file.read_text():
                problems.append(f"{page.name}: missing anchor {url}")
    return problems


def main() -> None:
    order = [lesson for part in COURSE["parts"] for lesson in part["lessons"]]
    chosen = sys.argv[1:] or order
    with ThreadPoolExecutor(8) as pool:
        results = list(pool.map(check_lesson, chosen))
    problems = [p for r in results for p in r[0]]
    if not sys.argv[1:]:
        problems += check_links()
        if sorted(order) != sorted(COURSE["lessons"]) or len(set(order)) != len(order):
            problems.append("course map: each lesson must be in exactly one part")
        planned = {info["file"] for info in COURSE["lessons"].values()}
        problems += [f"not in the course map: {f.name}" for f in ROOT.glob("lessons/*.html") if f.name not in planned]
    print("\n".join(problems))
    print(f"{sum(r[1] for r in results)} labs, {sum(r[2] for r in results)} questions (correct option is the longest in {sum(r[3] for r in results)}), {len(problems)} problem(s)")
    sys.exit(bool(problems))


if __name__ == "__main__":
    main()
