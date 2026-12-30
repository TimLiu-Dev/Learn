"""Compares your forward pass with the `transformers` library, step by step. You do not need to change this file.

    python compare.py                  both in 32 bits on the processor: this is the real check
    python compare.py --dtype float16  yours in 16 bits on the GPU, the reference as before
"""
import argparse
import sys
from pathlib import Path

import torch

sys.path.insert(0, str(Path.cwd()))
from smol import best_device, find_model, forward, load  # noqa: E402

TEXT = ("A phone app sends one request to a server. The server puts it into a queue, and the model writes the answer "
        "token by token. When many users ask at the same time, the server puts several requests into one batch. "
        "The capital of France is")
TOLERANCE = 1e-3


def reference(folder, ids):
    """(steps, scores) of the reference."""
    from transformers import AutoModelForCausalLM
    # Without dtype, transformers takes the type of the file, bfloat16 here. Its rounding would hide small mistakes.
    model = AutoModelForCausalLM.from_pretrained(folder, dtype=torch.float32)
    out = model(ids[None], output_hidden_states=True)  # [None] adds a dimension: a batch with one text
    return [step[0] for step in out.hidden_states], out.logits[0]


def difference(a, b):
    return float((a.float().cpu() - b.float().cpu()).abs().max())


@torch.inference_mode()
def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--dtype", choices=["float32", "bfloat16", "float16"], default="float32")
    args = parser.parse_args()
    from tokenizers import Tokenizer
    folder = find_model()
    ids = torch.tensor(Tokenizer.from_file(str(folder / "tokenizer.json")).encode(TEXT).ids)
    right_steps, right = reference(folder, ids)

    device = "cpu" if args.dtype == "float32" else best_device()
    config, w = load(folder, device, getattr(torch, args.dtype))
    steps = []
    mine = forward(ids.to(device), w, config, steps).float().cpu()

    # The last step of the reference is taken after the final norm, so it cannot be compared with x. The scores can.
    names = ["embedding"] + [f"layer {i}" for i in range(len(steps) - 1)]
    rows = [(name, difference(a, b)) for name, a, b in list(zip(names, steps, right_steps))[:-1]]
    rows.append(("scores", difference(mine, right)))
    first = next((name for name, value in rows if value > TOLERANCE), None)
    for name, value in rows:
        if name in ("embedding", "layer 0", "layer 1", "layer 28", "scores", first):
            print(f"{name:10}  largest difference {value:12.6f}")
    same = float((mine.argmax(-1) == right.argmax(-1)).float().mean())
    print(f"best token is the same at {same:.0%} of {len(ids)} positions, {args.dtype} on {device}")
    if args.dtype == "float32":
        print(f"Your port is right: everything is below {TOLERANCE}." if first is None
              else f"The first wrong step is: {first}. Look for the mistake there, not later.")


if __name__ == "__main__":
    main()
