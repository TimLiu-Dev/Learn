"""Run the test cases of Lesson 42 against a model server. For GGUF files, and for the Z13.

    LLM_BASE=http://localhost:9931/v1 python evaluate_server.py --name gguf-q4
    python ../42-lora/evaluate.py --compare tuned gguf-q4
"""
import argparse
import json
import os
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

HERE = Path(__file__).parent
sys.path[:0] = [str(HERE.parent), str(HERE.parent / "42-lora")]
os.environ.setdefault("LLM_BASE", "http://localhost:9931/v1")  # the default port of llama-server
from evaluate import RULES, SYSTEM, is_right, load_cases, report  # noqa: E402
from llm import chat  # noqa: E402

parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
parser.add_argument("--name", required=True)
parser.add_argument("--model")
parser.add_argument("--prompt", choices=["short", "rules"], default="short")
args = parser.parse_args()
cases = load_cases(HERE.parent / "42-lora" / "test_cases.jsonl")


def ask(case):
    messages = [{"role": "system", "content": RULES if args.prompt == "rules" else SYSTEM}, {"role": "user", "content": case["request"]}]
    return chat(messages, args.model, temperature=0, max_tokens=48, chat_template_kwargs={"enable_thinking": False}).text


with ThreadPoolExecutor(4) as pool:
    answers = list(pool.map(ask, cases))
rows = [{**case, "answer": answer.strip(), "right": is_right(answer, case["command"])} for case, answer in zip(cases, answers)]
(HERE.parent / "42-lora" / "results").mkdir(exist_ok=True)
(HERE.parent / "42-lora" / "results" / f"{args.name}.jsonl").write_text("".join(json.dumps(row, ensure_ascii=False) + "\n" for row in rows))
report(args.name, rows)
