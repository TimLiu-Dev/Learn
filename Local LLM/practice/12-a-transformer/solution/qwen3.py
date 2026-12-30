"""Qwen3-0.6B in numpy: a real model, with the same steps as the small model in the lesson.

    ../.venv/bin/python qwen3.py "The capital of France is"
"""
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))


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
    """
    heads, tokens, size = x.shape
    speed = theta ** (-np.arange(0, size, 2) / size)
    angle = np.arange(tokens)[:, None] * speed
    a, b = x[..., :size // 2], x[..., size // 2:]
    return np.concatenate([a * np.cos(angle) - b * np.sin(angle),
                           a * np.sin(angle) + b * np.cos(angle)], axis=-1).astype(np.float32)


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
    # 16 query heads, but only 8 heads for keys and values: two query heads share one.
    share_by = len(q) // len(k)
    k, v = k.repeat(share_by, axis=0), v.repeat(share_by, axis=0)
    scores = q @ k.transpose(0, 2, 1) / np.sqrt(size)
    scores[:, np.triu(np.ones((tokens, tokens), bool), 1)] = -np.inf
    mixed = (softmax(scores) @ v).transpose(1, 0, 2).reshape(tokens, -1)
    return mixed @ w[name + "o_proj"].T


def mlp(x, w, layer):
    """Two matrices up, multiplied with each other. One of them works as a gate (SwiGLU)."""
    name = f"layers.{layer}.mlp."
    gate = x @ w[name + "gate_proj"].T
    gate = gate / (1 + np.exp(-gate))  # SiLU: a soft version of max(0, x)
    return (gate * (x @ w[name + "up_proj"].T)) @ w[name + "down_proj"].T


def forward(ids, w, config):
    x = w["embed_tokens"][ids]
    for layer in range(config["num_hidden_layers"]):
        x = x + attention(norm(x, w[f"layers.{layer}.input_layernorm"]), w, layer, config)
        x = x + mlp(norm(x, w[f"layers.{layer}.post_attention_layernorm"]), w, layer)
    return norm(x[-1], w["norm"]) @ w["embed_tokens"].T  # only the last token matters here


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
