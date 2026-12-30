"""Let the half-trained model answer the training sentences, and make data for DPO and GRPO.

    python make_preferences.py ../42-lora/fused-early

Writes dpo/train.jsonl and dpo/valid.jsonl (pairs), grpo/train.jsonl and grpo/valid.jsonl (questions with the answer).
"""
import json
import sys
from pathlib import Path

HERE = Path(__file__).parent
sys.path[:0] = [str(HERE), str(HERE.parent / "42-lora")]
from evaluate import answers_of, load_cases  # noqa: E402
from make_data import SYSTEM, write_jsonl  # noqa: E402
from my_rewards import make_pair  # noqa: E402

for name in ("train", "valid"):
    cases = load_cases(HERE.parent / "42-lora" / "data" / f"{name}.jsonl")
    answers = answers_of(sys.argv[1], None, SYSTEM, cases)
    pairs = [make_pair(SYSTEM, case["request"], case["command"], answer) for case, answer in zip(cases, answers)]
    pairs = [pair for pair in pairs if pair]
    write_jsonl(HERE / "dpo" / f"{name}.jsonl", pairs)
    write_jsonl(HERE / "grpo" / f"{name}.jsonl", [{"system": SYSTEM, "prompt": c["request"], "answer": c["command"]} for c in cases])
    print(f"{name}: {len(cases)} sentences, {len(pairs)} wrong answers became pairs")
    if pairs:
        print("   ", json.dumps(pairs[0], ensure_ascii=False))
