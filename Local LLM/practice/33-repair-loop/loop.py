"""Write, test, repair. The tests decide when the work is finished, never the model.

    cd practice/33-repair-loop
    python3.11 loop.py tasks/release
    python3.11 loop.py tasks/impossible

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

    The state is a dict: status, best (code), failures (of the best code), rounds (list), without_progress, tokens.
    Each round is a dict: failed, kept, tokens, note. The notes go into the next prompt.
    """
    task = Path(task)
    file = task / "state.json"
    # 1. Load the state from the file, or create it: read code.py and check it once.
    # 2. While the status is "running", do one step, then save the state:
    #    - no failures: check hidden.py once (if it exists). Then the status is done or not_general.
    #    - max_rounds are used: budget
    #    - `patience` rounds without a better version: no_progress
    #    - otherwise one round: make_prompt, ask, extract_code, run_check. Keep the version only if fewer tests fail.
    raise NotImplementedError("repair")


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
