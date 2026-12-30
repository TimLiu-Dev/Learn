"""Write, test, repair. The tests decide when the work is finished, never the model.

    cd practice/33-repair-loop
    python3.11 solution/loop.py tasks/release
    python3.11 solution/loop.py tasks/impossible

Everything that the loop knows is in <task>/state.json. Stop it with Ctrl+C and start it again: it continues.
Delete state.json to start from zero.
"""
import json
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
PROMPT = """Repair this Python function. Return the complete corrected file in one ```python block, and nothing else.
Solve the general rule. Do not write special cases for the values in the tests.

Current file:
```python
{code}
```

Failing tests:
{failures}
{notes}"""


# --- 1. The check: it runs outside the model, in a new process, with a time limit -----------------

def run_check(code, check_file, seconds=10):
    """Return the list of failures. An empty list means: everything passes."""
    with tempfile.TemporaryDirectory() as folder:
        Path(folder, "code_under_test.py").write_text(code)
        shutil.copy(check_file, Path(folder, "check.py"))
        program = "import json, check; print('RESULT' + json.dumps(check.failures()))"
        try:
            done = subprocess.run([sys.executable, "-c", program], cwd=folder, capture_output=True, text=True, timeout=seconds)
        except subprocess.TimeoutExpired:
            return [f"The code did not finish in {seconds} seconds."]
    if done.returncode or "RESULT" not in done.stdout:
        return [(done.stderr or "The code stopped without a result.").strip()[-600:]]
    return json.loads(done.stdout.rsplit("RESULT", 1)[1])


# --- 2. The worker: one request with a fresh context ----------------------------------------------

def make_prompt(code, failures, notes):
    text = "\n".join(f"- {n}" for n in notes[-4:])
    return PROMPT.format(code=code.strip(), failures="\n".join(f"- {f}" for f in failures[:3]),
                         notes=f"\nEarlier rounds, do not repeat them:\n{text}" if text else "")


def extract_code(text):
    blocks = re.findall(r"```(?:python)?\n(.*?)```", text, re.S)
    return blocks[-1] if blocks else None


# --- 3. The loop -----------------------------------------------------------------------------------

def repair(task, ask, max_rounds=8, patience=3):
    """Return the state: status is done, no_progress, budget or not_general.

    ask(prompt, stuck) -> (text, tokens). stuck = rounds without a better version, so ask() can try harder.
    patience: stop after so many rounds without a better version.
    """
    task = Path(task)
    file = task / "state.json"
    if file.exists():
        state = json.loads(file.read_text())
    else:
        code = (task / "code.py").read_text()
        state = {"status": "running", "best": code, "failures": run_check(code, task / "visible.py"), "rounds": [], "without_progress": 0, "tokens": 0}
    save = lambda: file.write_text(json.dumps(state, indent=2))

    while state["status"] == "running":
        if not state["failures"]:
            hidden = task / "hidden.py"
            state["hidden"] = run_check(state["best"], hidden) if hidden.exists() else []
            state["status"] = "not_general" if state["hidden"] else "done"
        elif len(state["rounds"]) >= max_rounds:
            state["status"] = "budget"
        elif state["without_progress"] >= patience:
            state["status"] = "no_progress"
        else:
            notes = [r["note"] for r in state["rounds"]]
            text, tokens = ask(make_prompt(state["best"], state["failures"], notes), state["without_progress"])
            code = extract_code(text)
            failures = run_check(code, task / "visible.py") if code else ["The answer had no code block."]
            better = code is not None and len(failures) < len(state["failures"])
            state["rounds"].append({"failed": len(failures), "kept": better, "tokens": tokens,
                                    "note": f"A version was {'kept' if better else 'thrown away'}, {len(failures)} tests failed, first: {failures[0] if failures else 'none'}"})
            state["tokens"] += tokens
            state["without_progress"] = 0 if better else state["without_progress"] + 1
            if better:
                state["best"], state["failures"] = code, failures
        save()
    return state


def ask_local(prompt, stuck):
    """First try: fast, without thinking. After a round without progress: think. The same request again teaches nothing new."""
    sys.path.insert(0, str(next(p for p in HERE.parents if (p / "llm.py").exists())))
    from llm import chat
    reply = chat(prompt, max_tokens=6000 if stuck else 1500, temperature=0.6, chat_template_kwargs={"enable_thinking": stuck > 0})
    return reply.text, reply.usage["prompt_tokens"] + reply.usage["completion_tokens"]


if __name__ == "__main__":
    state = repair(sys.argv[1], ask_local)
    for number, r in enumerate(state["rounds"], 1):
        print(f"round {number}: {r['failed']} failed, {'kept' if r['kept'] else 'thrown away'}, {r['tokens']} tokens")
    print(f"=> {state['status']}, {state['tokens']} tokens. Still failing: {state['failures'] + state.get('hidden', []) or 'nothing'}")
    print(state["best"])
