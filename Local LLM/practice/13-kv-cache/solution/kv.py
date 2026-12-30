#!/usr/bin/env python3
"""How much memory does a conversation need?   python3.11 kv.py MODEL_FOLDER [TOKENS ...]"""
import json
import sys
from pathlib import Path


def kinds_of_layers(text):
    """One entry for each KV cache of the model: "full_attention", "sliding_attention" or "linear_attention"."""
    if "layer_types" in text:
        return list(text["layer_types"])
    layers = range(text["num_hidden_layers"])
    local = set(text.get("local_layer_ids", []))
    kinds = ["sliding_attention" if i in local else "full_attention" for i in layers]
    loop = text.get("loop_config")
    if loop:  # the layers from core_start to core_end run several times, and every pass has its own cache
        core = kinds[loop["core_start"]:loop["core_end"]]
        kinds = kinds[:loop["core_start"]] + core * loop["num_passes"] + kinds[loop["core_end"]:]
    return kinds


def kv_bytes(text, tokens):
    """Bytes for the KV cache of one conversation at 16 bit, with the fixed state of linear layers."""
    heads, size = text["num_key_value_heads"], text["head_dim"]
    window = text.get("sliding_window") or text.get("sliding_window_size")
    total = 0
    for kind in kinds_of_layers(text):
        if kind == "full_attention":
            total += 2 * text.get("num_global_key_value_heads", heads) * text.get("global_head_dim", size) * 2 * tokens
        elif kind == "sliding_attention":
            total += 2 * heads * size * 2 * min(tokens, window)
        else:
            total += text["linear_num_value_heads"] * text["linear_key_head_dim"] * text["linear_value_head_dim"] * 4
    return total


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    config = json.loads((Path(sys.argv[1]).expanduser() / "config.json").read_text())
    text = config.get("text_config", config)
    for tokens in [int(n) for n in sys.argv[2:]] or [1_000, 32_000, 100_000, 250_000]:
        print(f"{tokens:>9,} tokens: {kv_bytes(text, tokens) / 1e9:6.2f} GB")
