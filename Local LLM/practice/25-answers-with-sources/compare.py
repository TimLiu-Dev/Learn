"""The same questions for three methods. Results are saved after every question, so you can stop and continue.

    python3.11 compare.py search                 find passages for every question (loads the embedding model)
    python3.11 compare.py run rag                answer from the 6 best passages
    python3.11 compare.py run agent              let the agent search with grep and read
    python3.11 compare.py run everything         put all files into the prompt
    python3.11 compare.py table                  compare

Add --solution to use the finished answer.py. Add --limit 5 to stop after five new questions.
"""
import json
import re
import statistics
import sys
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
PRACTICE = HERE.parent
FOLDER = PRACTICE.parent / "research"
RESULTS = HERE / "results"
QUESTIONS = json.loads((PRACTICE / "23-document-search" / "questions.json").read_text(encoding="utf-8"))

arguments = sys.argv[1:]
if "--solution" in arguments:
    arguments.remove("--solution")
    sys.path.insert(0, str(HERE / "solution"))
limit = int(arguments.pop(arguments.index("--limit") + 1)) if "--limit" in arguments else len(QUESTIONS)


def save_passages():
    sys.path.insert(0, str(PRACTICE / "24-hybrid-search" / "solution"))
    from hybrid import HybridSearch  # this also finds the files of Lesson 23
    from embedder import Embedder
    search = HybridSearch(":memory:", Embedder())
    search.index(FOLDER)
    found = {q["question"]: search.search(q["question"], k=6) for q in QUESTIONS}
    (RESULTS / "passages.json").write_text(json.dumps(found, indent=1, ensure_ascii=False), encoding="utf-8")


def run(method):
    from agent import ask_agent
    from answer import ask, check
    files = {p.name: p.read_text(encoding="utf-8") for p in sorted(FOLDER.glob("*.md"))}
    whole = [{"id": name, "text": text} for name, text in files.items()]
    passages = json.loads((RESULTS / "passages.json").read_text(encoding="utf-8")) if method == "rag" else {}
    output = RESULTS / f"{method}.jsonl"
    done = {json.loads(line)["question"] for line in output.read_text(encoding="utf-8").splitlines()} if output.exists() else set()
    for q in [q for q in QUESTIONS if q["question"] not in done][:limit]:
        start = time.perf_counter()
        if method == "agent":
            reply, given = ask_agent(files, q["question"]), whole
        else:
            given = passages[q["question"]] if method == "rag" else whole
            reply = ask(q["question"], given)
        seconds = time.perf_counter() - start
        right = bool(re.search(q["answer"], reply["answer"], re.IGNORECASE)) and reply["found"] if q["relevant"] else not reply["found"]
        row = {**q, "right": right, "problems": check(reply, given), "seconds": round(seconds, 1), "reply": reply}
        with output.open("a", encoding="utf-8") as file:
            file.write(json.dumps(row, ensure_ascii=False) + "\n")
        print(f"{'right' if right else 'WRONG'} {seconds:5.1f} s  {q['question']}\n      {reply['answer'][:160]}\n      {row['problems'] or 'sources ok'}", flush=True)


def table():
    print(f"{'method':<12}{'right':>9}{'said not found':>17}{'bad sources':>14}{'tokens read':>14}{'seconds':>10}")
    for method in ("rag", "agent", "everything"):
        file = RESULTS / f"{method}.jsonl"
        if not file.exists():
            continue
        rows = [json.loads(line) for line in file.read_text(encoding="utf-8").splitlines()]
        known, unknown = [r for r in rows if r["relevant"]], [r for r in rows if not r["relevant"]]
        print(f"{method:<12}{sum(r['right'] for r in known):>5} / {len(known):<2}{sum(r['right'] for r in unknown):>13} / {len(unknown)}"
              f"{sum(bool(r['problems']) for r in rows):>14}"
              f"{statistics.median(r['reply']['usage'].get('prompt_tokens', 0) for r in rows):>14,.0f}"
              f"{statistics.median(r['seconds'] for r in rows):>10.1f}")


RESULTS.mkdir(exist_ok=True)
if arguments[:1] == ["search"]:
    save_passages()
elif arguments[:1] == ["run"] and arguments[1:2] and arguments[1] in ("rag", "agent", "everything"):
    run(arguments[1])
elif arguments[:1] == ["table"]:
    table()
else:
    raise SystemExit(__doc__)
