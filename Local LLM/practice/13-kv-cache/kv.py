#!/usr/bin/env python3
"""How much memory does a conversation need?   python3.11 kv.py MODEL_FOLDER [TOKENS ...]"""
import json
import sys
from pathlib import Path


def kinds_of_layers(text):
    """One entry for each KV cache of the model: "full_attention", "sliding_attention" or "linear_attention"."""
    if "layer_types" in text:
        return list(text["layer_types"])
    # TODO: Inkling 2 Mini has no layer_types. It has local_layer_ids: these layers use a sliding window.
    # All others use full attention. And look at loop_config: the layers from core_start to core_end (not included)
    # run num_passes times. Every pass has its own cache.
    raise NotImplementedError("kinds_of_layers")


def kv_bytes(text, tokens):
    """Bytes for the KV cache of one conversation at 16 bit, with the fixed state of linear layers."""
    # TODO: your function from the lab. Two names are different in some files:
    # sliding_window can be sliding_window_size, and many models have no global_... values.
    raise NotImplementedError("kv_bytes")


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    config = json.loads((Path(sys.argv[1]).expanduser() / "config.json").read_text())
    text = config.get("text_config", config)
    for tokens in [int(n) for n in sys.argv[2:]] or [1_000, 32_000, 100_000, 250_000]:
        print(f"{tokens:>9,} tokens: {kv_bytes(text, tokens) / 1e9:6.2f} GB")
