#!/usr/bin/env python3
"""Builds the course pages from tools/lessons/*.md and tools/reference/*.md.

    python3 tools/build.py

Standard library only. It stops with an error instead of writing a broken page.
"""
import html, json, pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
LEVELS = [("Junior", 1, 15, "1-junior-tally", "Tally"), ("Mid", 16, 35, "2-mid-fieldnotes", "FieldNotes"),
          ("Senior", 36, 47, "3-senior-pulsesync", "PulseSync")]
# Markdown files in the repository that also get a page in reference/
PAGES = {"setup": "PREFLIGHT.md", "plan": "CURRICULUM.md", "drills": "projects/0-drills/README.md", "tally": "projects/1-junior-tally/README.md",
         "fieldnotes": "projects/2-mid-fieldnotes/README.md", "pulsesync": "projects/3-senior-pulsesync/README.md"}
errors, questions = [], []
esc = html.escape

# ---------- syntax colours ----------
WORDS = {
    "kotlin": "abstract actual as by catch class companion const constructor data else enum expect false final finally for fun if import in inline interface internal is it lateinit null object open operator override package private public return sealed super suspend this throw true try typealias val var when while".split(),
    "swift": "actor any as associatedtype async await case catch class default defer deinit do else enum extension false final for func guard if import in init inout internal is let nil nonisolated override private protocol public return self some static struct super switch throw throws true try var weak where while".split(),
    "yaml": [], "bash": [], "toml": [], "sql": "SELECT FROM WHERE INSERT INTO UPDATE DELETE CREATE TABLE ALTER ADD COLUMN SET AND OR ORDER BY".split(),
}
def colour(code, lang):
    if lang not in WORDS: return esc(code)
    comment = r"#[^\n]*" if lang in ("yaml", "bash", "toml") else r"--[^\n]*" if lang == "sql" else r"//[^\n]*|/\*.*?\*/"
    out, pos = [], 0
    for m in re.finditer(rf'(?P<c>{comment})|(?P<s>"""(?:.*?)"""|"(?:\\.|[^"\\\n])*")|(?P<a>@\w+(?:\.\w+)*)|(?P<w>\b[A-Za-z_]\w*\b)', code, re.S):
        out.append(esc(code[pos:m.start()])); t = esc(m.group())
        kind = m.lastgroup
        if kind == "w": t = f'<b>{t}</b>' if m.group() in WORDS[lang] else t
        else: t = f'<i class="{kind}">{t}</i>'
        out.append(t); pos = m.end()
    return "".join(out) + esc(code[pos:])

# ---------- text ----------
def inline(s, where):
    parts = re.split(r"(`[^`]+`)", s)
    for i, p in enumerate(parts):
        if i % 2: parts[i] = f"<code>{esc(p[1:-1])}</code>"; continue
        p = esc(p, quote=False)
        p = re.sub(r"\[([^\]]+)\]\(([^)\s]+)\)", lambda m: link(m[1], m[2], where), p)
        p = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", p)
        parts[i] = re.sub(r"(?<![\w*])\*([^*\s][^*]*?)\*(?![\w*])", r"<em>\1</em>", p)
    # links and bold may contain `code`
    s = "".join(parts)
    s = re.sub(r"\*\*(.+?)\*\*", r"<strong>\1</strong>", s)
    return re.sub(r"\[([^\]]+)\]\(([^)\s]+)\)", lambda m: link(m[1], m[2], where), s)

def link(text, url, where):
    if m := re.fullmatch(r"L(\d+)", url): return f'<a href="../lessons/{page(int(m[1]))}">{text}</a>'
    if m := re.fullmatch(r"P:.-(?:\w+-)?(\w+)/README.md", url): url = f"../reference/{m[1]}.html"
    elif m := re.fullmatch(r"R:([\w-]+)(#.*)?", url): url = f"../reference/{m[1]}.html{m[2] or ''}"
    elif where in PAGES and not re.match(r"http|#", url): url = "../" + str((ROOT / PAGES[where]).parent.relative_to(ROOT) / url).removeprefix("./")
    if not re.match(r"http|#", url): local.append((where, url))
    return f'<a href="{esc(url)}">{text}</a>'
local = []

def codeblock(code, lang, caption=""):
    cap = f"<figcaption>{esc(caption)}</figcaption>" if caption else ""
    return f'<figure class="code">{cap}<pre><code>{colour(code.rstrip(), lang)}</code></pre></figure>'

def blocks(lines, where):
    """The small part of Markdown that the course uses."""
    out, i = [], 0
    while i < len(lines):
        l = lines[i]
        if not l.strip(): i += 1
        elif l.startswith("```"):
            lang, _, cap = l[3:].strip().partition(" "); j = i + 1
            while not lines[j].startswith("```"): j += 1
            out.append(codeblock("\n".join(lines[i + 1:j]), lang, cap)); i = j + 1
        elif l.startswith(":::"):
            name, _, arg = l[3:].strip().partition(" ")
            if name == "file":
                out.append(include(arg, where)); i += 1; continue
            j, fence = i + 1, False
            while lines[j].strip() != ":::" or fence:
                fence ^= lines[j].startswith("```"); j += 1
            out.append(SPECIAL[name](arg, lines[i + 1:j], where)); i = j + 1
        elif m := re.match(r"(#{2,4}) (.*)", l):
            n = len(m[1]); ident = re.sub(r"[^a-z0-9]+", "-", m[2].lower()).strip("-")
            out.append(f'<h{n} id="{ident}">{inline(m[2], where)}</h{n}>'); i += 1
        elif l.startswith("|"):
            rows = []
            while i < len(lines) and lines[i].startswith("|"):
                rows.append([c.strip().replace("\\|", "|") for c in re.split(r"(?<!\\)\|", lines[i])[1:-1]]); i += 1
            head, body = rows[0], rows[2:]
            if any(len(r) != len(head) for r in body): errors.append(f"{where}: uneven table row under {head}")
            out.append('<div class="table"><table><thead><tr>' + "".join(f"<th>{inline(c, where)}</th>" for c in head) + "</tr></thead><tbody>"
                       + "".join("<tr>" + "".join(f"<td>{inline(c, where)}</td>" for c in r) + "</tr>" for r in body) + "</tbody></table></div>")
        elif re.match(r"(-|\d+\.) ", l):
            tag = "ul" if l[0] == "-" else "ol"; items = []
            while i < len(lines) and (re.match(r"(-|\d+\.) ", lines[i]) or lines[i].startswith("  ") and lines[i].strip()):
                if lines[i].startswith("  "): items[-1] += " " + lines[i].strip()
                else: items.append(re.sub(r"^(-|\d+\.) ", "", lines[i]))
                i += 1
            out.append(f"<{tag}>" + "".join(f"<li>{inline(t, where)}</li>" for t in items) + f"</{tag}>")
        else:
            para = []
            while i < len(lines) and lines[i].strip() and not re.match(r"```|:::|#{2,4} |\||(-|\d+\.) ", lines[i]):
                para.append(lines[i].strip()); i += 1
            out.append(f"<p>{inline(' '.join(para), where)}</p>")
    return "\n".join(out)

# ---------- special blocks ----------
def include(arg, where):
    """:::file path | text on first line | text on last line   -> code from a project that really compiles.
    A last text of } means: the whole block."""
    path, start, end = [a.strip() for a in (arg.split(" | ") + ["", ""])[:3]]
    f = ROOT / "projects" / path
    if not f.exists(): errors.append(f"{where}: no file {path}"); return ""
    lines = f.read_text().split("\n")
    a = next((i for i, l in enumerate(lines) if start in l), None) if start else 0
    b = None
    if a is not None and end == "}":  # the whole block that opens on the first line
        depth = 0
        for i in range(a, len(lines)):
            depth += sum(lines[i].count(c) for c in "{(") - sum(lines[i].count(c) for c in "})")
            if depth <= 0 and "{" in "".join(lines[a:i + 1]) + ("{" if "(" in lines[a] else ""): b = i; break
    elif a is not None: b = next((i for i in range(a, len(lines)) if end in lines[i]), None) if end else len(lines) - 1
    if a is None or b is None: errors.append(f"{where}: '{start}' .. '{end}' not found in {path}"); return ""
    part = lines[a:b + 1]; pad = min((len(l) - len(l.lstrip()) for l in part if l.strip()), default=0)
    lang = {".kt": "kotlin", ".kts": "kotlin", ".swift": "swift", ".toml": "toml", ".xml": "xml", ".yml": "yaml", ".properties": "bash"}.get(f.suffix, "text")
    return codeblock("\n".join(l[pad:] for l in part), lang, "projects/" + path)

def quiz(arg, lines, where):
    options = []
    for l in lines:
        if m := re.match(r"([*-]) (.*?) \| (.*)", l): options.append((m[2], m[3], m[1] == "*"))
        elif l.strip(): errors.append(f"{where}: bad quiz line: {l}")
    sizes = [len(o[0]) for o in options]
    if sum(o[2] for o in options) != 1 or len(options) < 3: errors.append(f"{where}: quiz needs one right answer and 3 options: {arg}")
    elif max(sizes) > 1.35 * min(sizes) + 3: errors.append(f"{where}: option lengths {sizes} give a clue: {arg}")
    qid = f"{where}.{sum(q['id'].startswith(where + '.') for q in questions) + 1}"
    questions.append({"id": qid, "lesson": int(where), "q": inline(arg, where), "o": [[inline(t, where), inline(w, where), ok] for t, w, ok in options]})
    longest = max(sizes)
    clue_stats.append(sizes.count(longest) == 1 and options[sizes.index(longest)][2])
    return f'<section class="quiz" data-q="{qid}"></section>'
clue_stats = []

def gaps(arg, lines, where):
    """Code with [[answer||other answer]] gaps, hint: and why: lines."""
    a = next(i for i, l in enumerate(lines) if l.startswith("```")); b = next(i for i in range(a + 1, len(lines)) if lines[i].startswith("```"))
    lang = lines[a][3:].strip(); code = "\n".join(lines[a + 1:b]); answers = []
    def hole(m): answers.append(m[1].split("||")); return f"\x00{len(answers) - 1}\x01"
    marked = re.sub(r"\[\[(.+?)\]\](?!\])", hole, code)
    if not answers: errors.append(f"{where}: gaps block without gaps")
    shown = re.sub("\x00(\\d+)\x01", lambda m: f'<input class="gap" size="{max(4, len(answers[int(m[1])][0]))}" aria-label="gap {int(m[1]) + 1}" data-a="{esc(json.dumps(answers[int(m[1])]))}" autocapitalize="off" autocomplete="off" spellcheck="false">', colour(marked, lang))
    hints = [l[5:].strip() for l in lines[b + 1:] if l.startswith("hint:")]; why = [l[4:].strip() for l in lines[b + 1:] if l.startswith("why:")]
    if not hints or not why: errors.append(f"{where}: gaps need hint: and why:")
    return (f'<section class="gaps"><h4>Fill the gaps: {inline(arg, where)}</h4>{blocks(lines[:a], where)}<pre><code>{shown}</code></pre>'
            f'<div class="bar"><button class="check">Check</button><button class="hint quiet">Hint</button><button class="show quiet">Show answer</button><span class="result" role="status"></span></div>'
            f'<ol class="hints" hidden>' + "".join(f"<li hidden>{inline(h, where)}</li>" for h in hints) + "</ol>"
            f'<div class="why" hidden><strong>Why:</strong> {inline(" ".join(why), where)}</div></section>')

def drill(arg, lines, where):
    n = f"{int(where):02d}"; base = ROOT / "projects/0-drills/src"
    starter, solution = (base / d / f"kotlin/drills/Lesson{n}.kt" for d in ("exercises", "solutions"))
    if not starter.exists() or not solution.exists(): errors.append(f"{where}: no drill files"); return ""
    hints = "".join(f"<details><summary>Hint {i + 1}</summary><p>{inline(l[5:].strip(), where)}</p></details>" for i, l in enumerate(x for x in lines if x.startswith("hint:")))
    note = " ".join(l[4:].strip() for l in lines if l.startswith("why:"))
    strip = lambda f: re.sub(r"\A.*?\n\n(import [^\n]*\n)*\n?", "", f.read_text(), flags=re.S)
    return (f'<section class="drill"><h4>Code drill: real compiler, real tests</h4><p>{inline(arg, where)}</p>'
            f'<p>Open <code>projects/0-drills/src/exercises/kotlin/drills/Lesson{n}.kt</code>, replace the starter, and run:</p>'
            + codeblock(f'cd projects/0-drills\n./gradlew jvmTest --tests "*Lesson{n}*"', "bash") + codeblock(strip(starter), "kotlin", f"Lesson{n}.kt (starter)")
            + hints + f'<details class="answer"><summary>Reference solution. Open it after your tests pass, or after 30 honest minutes.</summary>{codeblock(strip(solution), "kotlin")}<p>{inline(note, where)}</p></details></section>')

def steps(arg, lines, where):
    items = [l[2:] for l in lines if l.startswith("- ")]
    return f'<section class="steps"><h4>{inline(arg or "Do it now", where)}</h4><ul>' + "".join(f'<li><label><input type="checkbox" data-step="{where}.{sum(1 for _ in items[:i])}.{esc(re.sub(r"[^a-z]", "", (arg or "do").lower())[:12])}"><span>{inline(t, where)}</span></label></li>' for i, t in enumerate(items)) + "</ul></section>"

def recall(arg, lines, where): return f'<details class="recall"><summary>{inline(arg, where)}</summary>{blocks(lines, where)}</details>'
def callout(kind): return lambda arg, lines, where: f'<aside class="{kind}"><strong>{inline(arg, where)}</strong>{blocks(lines, where)}</aside>'
SPECIAL = dict(quiz=quiz, gaps=gaps, drill=drill, steps=steps, recall=recall, note=callout("note"), warn=callout("warn"))

# ---------- pages ----------
def load(path):
    head, _, body = path.read_text().partition("\n---\n"); meta = {"also": []}
    for l in head.split("\n"):
        k, _, v = l.partition(": ")
        meta["also"].append(v) if k == "also" else meta.__setitem__(k, v)
    meta["body"] = body.split("\n"); meta["path"] = path
    return meta

lessons = {int(p.name[:2]): load(p) for p in sorted((ROOT / "tools/lessons").glob("*.md"))}
refs = {p.stem: load(p) for p in sorted((ROOT / "tools/reference").glob("*.md"))}
def load_page(path):
    title, _, body = path.read_text().partition("\n"); return {"title": title.removeprefix("# "), "body": body.split("\n")}
extra = {k: load_page(ROOT / v) for k, v in PAGES.items()}
def page(n):
    if n not in lessons: errors.append(f"link to missing lesson {n}"); return "#"
    return f"{n:04d}-{lessons[n]['path'].stem[3:]}.html"
def level(n): return next(l for l in LEVELS if l[1] <= n <= l[2])

def shell(title, body, depth="../", cls=""):
    return f'''<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{esc(title)}</title>
<link rel="stylesheet" href="{depth}assets/style.css">
</head>
<body class="{cls}">
<nav class="top"><a href="{depth}index.html">KMP 2027</a><span><a href="{depth}review.html">Review</a> <a href="{depth}reference/glossary.html">Glossary</a></span></nav>
<main>
{body}
</main>
<script src="{depth}assets/questions.js"></script>
<script src="{depth}assets/course.js"></script>
</body>
</html>
'''

def lesson_html(n, m):
    w = str(n); name, _, _, project, app = level(n)
    body = blocks(m["body"], w)
    if "quiz" not in body: errors.append(f"{w}: no quiz")
    if not re.search(r'class="(gaps|drill|steps)"', body): errors.append(f"{w}: nothing to practise")
    t, url = [x.strip() for x in m["read"].split(" | ")]
    also = "".join(f"<li>{inline(a, w)}</li>" for a in m["also"])
    prev = f'<a href="{page(n - 1)}">Back: {esc(lessons[n - 1]["title"])}</a>' if n - 1 in lessons else "<span></span>"
    nxt = f'<a href="{page(n + 1)}">Next: {esc(lessons[n + 1]["title"])}</a>' if n + 1 in lessons else "<span></span>"
    return shell(f'{n}. {m["title"]}', f'''<header><p class="meta">{name} · Lesson {n} · about {m["minutes"]} minutes</p>
<h1>{inline(m["title"], w)}</h1>
<p class="win"><strong>After this you can</strong> {inline(m["win"], w)}</p></header>
{body}
<section class="more"><h2>Go deeper</h2>
<p><strong>Read next:</strong> <a href="{esc(url)}">{esc(t)}</a></p>
{f"<ul>{also}</ul>" if also else ""}
<p>Stuck, or curious about an edge case? Ask your teacher in Claude Code. Mention lesson {n} and paste your code or error.</p></section>
<div class="finish"><button id="done" data-lesson="{n}">Mark lesson {n} as done</button></div>
<nav class="pager">{prev}{nxt}</nav>''', cls=name.lower())

def index_html():
    sections = ""
    for name, a, b, project, app in LEVELS:
        rows = "".join(f'<li data-lesson="{n}"><a href="lessons/{page(n)}"><span class="n">{n}</span><span><strong>{esc(m["title"])}</strong><small>{esc(m["win"][0].upper() + m["win"][1:])}</small></span><span class="min">{m["minutes"]} min</span></a></li>' for n, m in lessons.items() if a <= n <= b)
        intro = {"Junior": "Build one small app for Android and iOS, and understand every file in it.",
                 "Mid": "Own a feature end to end: network, database, sync, iOS and release.",
                 "Senior": "Make decisions for a team: structure, migration, performance, risk and design."}[name]
        sections += f'<section class="level {name.lower()}"><h2>{name}</h2><p>{intro}</p><div class="meter"><i></i></div><ol class="lessons">{rows}</ol><p class="project">Project: <a href="reference/{app.lower()}.html">{app}</a></p></section>'
    sheets = "".join(f'<li><a href="reference/{k}.html">{esc(m["title"])}</a></li>' for k, m in refs.items())
    return shell("Kotlin Multiplatform 2027", f'''<header><h1>Kotlin Multiplatform, junior to senior</h1>
<p class="win">{len(lessons)} short lessons, 17 code drills and three apps you can show.</p>
<p><a id="next" class="button" href="lessons/{page(1)}">Start lesson 1</a> <a id="due" class="button quiet" href="review.html">Review</a> <button id="copy" class="quiet">Copy my progress</button></p>
<p>New here? Do the <a href="reference/setup.html">setup</a> first, then read the <a href="reference/plan.html">master plan</a>.</p></header>
{sections}
<section><h2>Quick reference</h2><ul class="sheets">{sheets}<li><a href="reference/drills.html">All 17 drills</a></li></ul></section>''', depth="", cls="home")

REVIEW = '''<header><h1>Review</h1><p class="win">Questions come back after 1, 3, 7, 21 and 60 days. A wrong answer starts again at 1.</p></header>
<div id="review"></div>'''

def main():
    out = {f"lessons/{page(n)}": lesson_html(n, m) for n, m in lessons.items()}
    out |= {f"reference/{k}.html": shell(m["title"], f'<header><p class="meta">Quick reference</p><h1>{esc(m["title"])}</h1></header>' + blocks(m["body"], k), cls="sheet") for k, m in refs.items()}
    out |= {f"reference/{k}.html": shell(m["title"], f'<header><p class="meta">From {PAGES[k]}</p><h1>{esc(m["title"])}</h1></header>' + blocks(m["body"], k), cls="sheet") for k, m in extra.items()}
    out |= {"index.html": index_html(), "review.html": shell("Review", REVIEW, depth="", cls="review"),
            "assets/questions.js": "window.KMP_QUESTIONS = " + json.dumps(questions, ensure_ascii=False, indent=0) + ";\n"}
    if sorted(lessons) != list(range(1, len(lessons) + 1)): errors.append("lesson numbers have a hole")
    for where, url in local:
        target = (ROOT / "lessons" / url.split("#")[0]).resolve()
        rel = target.relative_to(ROOT) if target.is_relative_to(ROOT) else None
        if str(rel) not in out and not target.exists(): errors.append(f"{where}: broken link {url}")
        elif "#" in url and str(rel) in out and f'id="{url.split("#")[1]}"' not in out[str(rel)]: errors.append(f"{where}: no heading for {url}")
    if clue_stats and sum(clue_stats) > 0.45 * len(clue_stats): errors.append(f"the right answer is the longest in {sum(clue_stats)} of {len(clue_stats)} quizzes")
    if errors: sys.exit("NOT BUILT\n  " + "\n  ".join(errors))
    for path, text in out.items():
        f = ROOT / path; f.parent.mkdir(exist_ok=True); f.write_text(text)
    words = [len(re.sub(r"<[^>]+>|\s+", " ", re.sub(r"<pre.*?</pre>", "", out[f"lessons/{page(n)}"], flags=re.S)).split()) for n in lessons]
    print(f"Built {len(lessons)} lessons, {len(refs)} sheets, {len(questions)} questions. Longest option was right in {sum(clue_stats)}. Words per lesson: {min(words)} to {max(words)}.")

if __name__ == "__main__": main()
