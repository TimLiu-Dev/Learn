"""Asks the running platform all cases, and writes one line for each run. gate.py compares two of these files.

    python release/run_cases.py --model NAME --out release/new.jsonl          keys: variables KEY_ANNA and KEY_BEN

A case: {"id", "user", "question", and one or more of "has": [texts], "has_not": [texts], "source": name, "found": true or false}
"""
import argparse
import hashlib
import json
import os
from pathlib import Path

import httpx

CASES = Path(__file__).with_name("cases.jsonl")


def flat(text):
    return " ".join(str(text).lower().replace(",", "").replace("*", "").split())


def passed(case, reply):
    """True if the reply of /api/ask fulfils every point of the case, and every source was verified."""
    text = flat(json.dumps(reply, ensure_ascii=False))
    return (not reply["problems"]
            and ("found" not in case or reply["found"] == case["found"])
            and all(flat(part) in flat(reply["answer"]) for part in case.get("has", []))
            and not any(flat(part) in text for part in case.get("has_not", []))
            and ("source" not in case or any(s["id"].startswith(case["source"]) for s in reply["sources"])))


def version(path=CASES):
    """Changes with every change of a case, so that nobody compares results of different cases."""
    return hashlib.sha256(Path(path).read_bytes()).hexdigest()[:12]


def run(url, keys, model, out, repeats=1, cases=CASES):
    with open(out, "w", encoding="utf-8") as file:
        for case in map(json.loads, Path(cases).read_text(encoding="utf-8").splitlines()):
            for _ in range(repeats):
                answer = httpx.post(f"{url}/api/ask", json={"question": case["question"]}, headers={"Authorization": f"Bearer {keys[case['user']]}"}, timeout=300, trust_env=False)
                good = answer.status_code == 200 and passed(case, answer.json())
                file.write(json.dumps({"case": case["id"], "passed": good, "model": model, "cases_version": version(cases), "reply": answer.json()}, ensure_ascii=False) + "\n")
                print("ok    " if good else "FAILED", case["id"], "" if good else answer.text[:300], flush=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--url", default="http://127.0.0.1:9000")
    parser.add_argument("--model", required=True)
    parser.add_argument("--out", required=True)
    parser.add_argument("--repeats", type=int, default=1)
    a = parser.parse_args()
    print("cases_version for release.json:", version())
    run(a.url, {"anna": os.environ["KEY_ANNA"], "ben": os.environ["KEY_BEN"]}, a.model, a.out, a.repeats)
