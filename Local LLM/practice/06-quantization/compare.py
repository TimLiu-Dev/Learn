"""Compare quantized copies of a model with the original.

    python compare.py Qwen/Qwen3-0.6B quants/8 quants/4 quants/3

Every model gets the same texts and the same questions, and always takes its first choice.
It uses the functions in metrics.py. Everything runs in this process: no server is needed.
"""
import pathlib
import random
import sys

import mlx.core as mx
import numpy as np
from mlx_lm import generate, load

from metrics import lost_and_gained, mean_kl, same_first_choice

HERE = pathlib.Path(__file__).resolve().parent
TEXTS = next(p for p in (HERE / "texts.txt", HERE.parent / "texts.txt") if p.exists()).read_text().split("\n---\n")


def questions(count=120):
    """Short tasks with one correct answer. The fixed seed gives every model the same questions."""
    r = random.Random(7)
    cities = ["Lyon", "Osaka", "Porto", "Quito", "Turku", "Accra"]
    names = ["Mira", "Jonas", "Aiko", "Pavel", "Lina", "Omar"]
    for n in range(count):
        kind = n % 4
        if kind == 0:
            a, b = r.randint(100, 899), r.randint(100, 899)
            yield f"What is {a} + {b}? Answer with the number only.", str(a + b)
        elif kind == 1:
            a, b = r.randint(12, 29), r.randint(3, 9)
            yield f"What is {a} * {b}? Answer with the number only.", str(a * b)
        elif kind == 2:
            (n1, n2), (c1, c2) = r.sample(names, 2), r.sample(cities, 2)
            yield f"{n1} lives in {c1}. {n2} moved from {c1} to {c2}. In which city does {n2} live now? Answer with one word.", c2
        else:
            code = "".join(r.choice("ABCDEFGHJKLMNP23456789") for _ in range(8))
            yield f"Write this code backwards, without spaces: {code[:4]}", code[:4][::-1]


def answer(model, tokenizer, question):
    prompt = tokenizer.apply_chat_template([{"role": "user", "content": question}], add_generation_prompt=True, enable_thinking=False)
    return generate(model, tokenizer, prompt, max_tokens=24)  # without a sampler, generate() takes the first choice


def scores(model, tokenizer, text):
    logits = model(mx.array([tokenizer.encode(text)]))[0].astype(mx.float32)
    return np.array(logits)


def main(original, *others):
    tasks = list(questions())
    model, tokenizer = load(original)
    reference = [scores(model, tokenizer, text) for text in TEXTS]
    reference_ok = [right in answer(model, tokenizer, q) for q, right in tasks]
    positions = sum(len(r) for r in reference)
    print(f"{positions} positions of text, {len(tasks)} questions")
    print(f"{'model':<24}{'KL':>9}{'same choice':>13}{'right':>8}{'lost':>7}{'gained':>8}")
    print(f"{original[-23:]:<24}{0:>9.4f}{1:>13.1%}{sum(reference_ok):>8}")
    for path in others:
        model, tokenizer = load(path)
        kl = same = 0
        for text, before in zip(TEXTS, reference):
            after = scores(model, tokenizer, text)
            kl += mean_kl(before, after) * len(before) / positions
            same += same_first_choice(before, after) * len(before) / positions
        ok = [right in answer(model, tokenizer, q) for q, right in tasks]
        lost, gained = lost_and_gained(reference_ok, ok)
        print(f"{path[-23:]:<24}{kl:>9.4f}{same:>13.1%}{sum(ok):>8}{lost:>7}{gained:>8}", flush=True)


if __name__ == "__main__":
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    main(*sys.argv[1:])
