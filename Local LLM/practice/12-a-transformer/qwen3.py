"""Qwen3-0.6B in numpy: a real model, with the same steps as the small model in the lesson.

    .venv/bin/python qwen3.py "The capital of France is"
"""
import sys

import numpy as np


def softmax(x):
    e = np.exp(x - x.max(axis=-1, keepdims=True))
    return e / e.sum(axis=-1, keepdims=True)


def norm(x, scale):
    """The norm of the lesson, times one learned number per channel. A channel is one place in the vector."""
    return x / np.sqrt((x * x).mean(axis=-1, keepdims=True) + 1e-6) * scale


def rotate(x, theta):
    """Rotary position embedding (RoPE). x has the shape (heads, tokens, size).

    Pair number i of token number t is rotated by the angle t / theta ** (2 * i / size).
    A pair is one channel of the first half and the same channel of the second half.
    To rotate the pair (a, b):  a * cos(angle) - b * sin(angle)  and  b * cos(angle) + a * sin(angle)

    Useful: np.outer(np.arange(tokens), speeds) is the table of all angles, (tokens, size / 2).
    x[..., :size // 2] is the first half of every vector. np.concatenate([a, b], axis=-1) joins two halves.
    """
    raise NotImplementedError("rotate")


def attention(x, w, layer, config):
    tokens, size = len(x), config["head_dim"]
    name = f"layers.{layer}.self_attn."

    def split(part, heads):
        return (x @ w[name + part].T).reshape(tokens, heads, size).transpose(1, 0, 2)

    q = split("q_proj", config["num_attention_heads"])
    k = split("k_proj", config["num_key_value_heads"])
    v = split("v_proj", config["num_key_value_heads"])
    q = rotate(norm(q, w[name + "q_norm"]), config["rope_theta"])
    k = rotate(norm(k, w[name + "k_norm"]), config["rope_theta"])
    # TODO: 16 query heads, but only 8 heads for keys and values. Two query heads share one: k.repeat(2, axis=0), and v too.
    # Then the same as in the lesson: scores, causal mask, softmax, mix the values, join the heads.
    # The matrices here are stored turned: write `x @ matrix.T`. The output matrix is w[name + "o_proj"].
    raise NotImplementedError("attention")


def mlp(x, w, layer):
    """Two matrices up, multiplied with each other. One of them works as a gate (SwiGLU)."""
    name = f"layers.{layer}.mlp."
    # TODO: gate = SiLU(x @ gate_proj.T), and SiLU(a) = a / (1 + exp(-a)).
    # Multiply gate and x @ up_proj.T number by number. Then down_proj.
    raise NotImplementedError("mlp")


def forward(ids, w, config):
    x = w["embed_tokens"][ids]
    # TODO: all layers, each with two residual additions. The scale numbers of the two norms are
    # w[f"layers.{layer}.input_layernorm"] and w[f"layers.{layer}.post_attention_layernorm"].
    # At the end: the norm with w["norm"], then the scores for every token of the vocabulary.
    # Return the scores after the LAST token only.
    raise NotImplementedError("forward")


if __name__ == "__main__":
    from tokenizers import Tokenizer
    from weights import find_model, load

    folder = find_model()
    if not folder:
        sys.exit("Qwen3-0.6B-4bit is not on this machine. The lesson says how to get it.")
    config, w = load(folder)
    tokenizer = Tokenizer.from_file(str(folder / "tokenizer.json")).compile()
    ids = tokenizer.encode(sys.argv[1] if len(sys.argv) > 1 else "The capital of France is").ids
    for step in range(6):
        shares = softmax(forward(ids, w, config))
        if step == 0:
            for i in np.argsort(-shares)[:5]:
                print(f"{shares[i]:6.1%}  {tokenizer.decode([int(i)])!r}")
        ids.append(int(shares.argmax()))
    print(tokenizer.decode(ids))
