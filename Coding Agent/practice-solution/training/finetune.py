"""Fine-tune a small open language model on a Mac with Apple silicon.

  python finetune.py data       write data/train.jsonl, valid.jsonl and test.jsonl
  python finetune.py measure    the model without training: with a short prompt, and with the rules
  python finetune.py train      LoRA. The result is a small folder: adapter/
  python finetune.py measure    now also with the adapter
"""

import json
import re
import subprocess
import sys
from pathlib import Path

from support_messages import QUEUES, RULES, make_rows, split_rows, test_sample

MODEL = "mlx-community/Qwen3-0.6B-4bit"  # about 350 MB, licence Apache 2.0
HERE = Path(__file__).resolve().parent
SHORT = "Give the Fernhill queue for this support message. Answer only with the code."
LONG = f"{SHORT}\n{RULES}\nExample: my parcel was billed to the wrong card -> K1\nExample: the letters in the menu are too pale -> K4"


def as_example(row: dict) -> dict:
    """One training example in chat form: {"messages": [system SHORT, user text, assistant queue]}.
    Only the short prompt: the model must learn the rules from the examples, not read them."""
    # >>> your part: as_example
    return {"messages": [{"role": "system", "content": SHORT}, {"role": "user", "content": row["text"]}, {"role": "assistant", "content": row["queue"]}]}
    # <<< end


def read_queue(answer: str) -> str | None:
    """The queue in an answer, or None. "K3", " k3." and "Queue: K3" are K3. Two different codes, or none, is None: we do not guess.
    "K12" and "OK1" are not K1."""
    # >>> your part: read_queue
    found = {code.upper() for code in re.findall(r"\b(k[1-5])\b", answer, re.I)}
    return found.pop() if len(found) == 1 else None
    # <<< end


def write_data() -> None:
    (HERE / "data").mkdir(exist_ok=True)
    for name, rows in zip(("train", "valid", "test"), split_rows(make_rows())):
        (HERE / "data" / f"{name}.jsonl").write_text("".join(json.dumps(as_example(row)) + "\n" for row in rows))
        print(name, len(rows))


def train() -> None:
    """--mask-prompt: learn only from the answer, not from the user's text."""
    subprocess.run([sys.executable, "-m", "mlx_lm", "lora", "--model", MODEL, "--train", "--data", str(HERE / "data"), "--adapter-path", str(HERE / "adapter"),
                    "--mask-prompt", "--iters", "200", "--batch-size", "8", "--num-layers", "8", "--learning-rate", "1e-4", "--steps-per-eval", "50", "--seed", "1"], check=True)


def measure() -> None:
    from mlx_lm import generate, load

    rows = test_sample(make_rows())
    versions = [("short prompt", SHORT, None), ("prompt with rules", LONG, None)]
    if (HERE / "adapter" / "adapters.safetensors").exists():
        versions.append(("adapter, short prompt", SHORT, str(HERE / "adapter")))
    for name, system, adapter in versions:
        model, tokenizer = load(MODEL, adapter_path=adapter)
        right, by_queue = 0, {queue: [0, 0] for queue in QUEUES}  # [right, all]
        for row in rows:
            prompt = tokenizer.apply_chat_template([{"role": "system", "content": system}, {"role": "user", "content": row["text"]}], add_generation_prompt=True, enable_thinking=False)
            ok = read_queue(generate(model, tokenizer, prompt=prompt, max_tokens=8)) == row["queue"]
            right += ok
            by_queue[row["queue"]][0] += ok
            by_queue[row["queue"]][1] += 1
        print(f"{name:22} {right:3} of {len(rows)} right   per queue: {', '.join(f'{q} {a}/{b}' for q, (a, b) in by_queue.items())}", flush=True)


if __name__ == "__main__":
    commands = {"data": write_data, "train": train, "measure": measure}
    if len(sys.argv) != 2 or sys.argv[1] not in commands:
        sys.exit(__doc__)
    commands[sys.argv[1]]()
