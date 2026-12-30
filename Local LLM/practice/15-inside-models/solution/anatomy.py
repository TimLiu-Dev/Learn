#!/usr/bin/env python3
"""Where are the bytes of a model, and how many are read for one token?

    python3.11 anatomy.py MODEL_FOLDER [bandwidth in GB/s, default 614]
    python3.11 anatomy.py MODEL_FOLDER names

It reads only the headers of the safetensors files, so it is fast for any size.
"""
import json
import re
import struct
import sys
from collections import Counter
from pathlib import Path


def kind_of(name):
    """Which part of the model does this tensor belong to?"""
    if re.search(r"vision|visual|audio|multi_modal", name):
        return "vision and audio"
    if re.search(r"(^|\.)mtp\.|markov_head", name):
        return "MTP"
    if "ngram" in name:
        return "n-gram table"
    if re.search(r"\.embed(_tokens)?\.", name):
        return "embedding"
    if re.search(r"switch_mlp|\.experts\.", name):
        return "experts"
    return "always read"


def tensors(folder):
    """Yields (name, bytes) for every tensor of the model."""
    for path in sorted(folder.glob("*.safetensors")):
        with open(path, "rb") as file:
            header = json.loads(file.read(struct.unpack("<Q", file.read(8))[0]))
        for name, info in header.items():
            if name != "__metadata__":
                start, end = info["data_offsets"]
                # A separate mtp.safetensors file has names without "mtp".
                yield ("mtp." + name if path.name.startswith("mtp") else name), end - start


def read_share(kind, text, tied):
    """Which part of these bytes is read for one written token?"""
    if kind == "always read":
        return 1
    if kind == "experts":
        experts = text.get("num_experts") or text.get("n_routed_experts")
        return text["num_experts_per_tok"] / experts
    if kind == "embedding" and tied:
        return 1  # the same table is used again at the end, to score every token
    return 0  # tables: only a few rows. MTP and vision: not used when the model writes plain text


def passes(name, text):
    """How often does the model run the layer of this tensor for one token?"""
    loop, layer = text.get("loop_config"), re.search(r"layers\.(\d+)\.", name)
    if loop and layer and loop["core_start"] <= int(layer[1]) < loop["core_end"]:
        return loop["num_passes"]
    return 1


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    folder = Path(sys.argv[1]).expanduser()
    if sys.argv[2:] == ["names"]:
        for name in sorted({re.sub(r"\.\d+\.", ".N.", name) for name, _ in tensors(folder)}):
            print(name)
        return
    bandwidth = float(sys.argv[2]) if len(sys.argv) > 2 else 614
    config = json.loads((folder / "config.json").read_text())
    text = config.get("text_config", config)
    tied = config.get("tie_word_embeddings", False)
    stored, read = Counter(), Counter()
    for name, size in tensors(folder):
        kind = kind_of(name)
        stored[kind] += size
        read[kind] += size * read_share(kind, text, tied) * passes(name, text)
    print(f"{folder.name}\n{'part':<18}{'on disk':>10}{'read per token':>17}")
    for kind, size in stored.most_common():
        print(f"{kind:<18}{size / 1e9:>7.2f} GB{read[kind] / 1e9:>14.2f} GB")
    total = sum(read.values()) / 1e9
    print(f"{'together':<18}{sum(stored.values()) / 1e9:>7.2f} GB{total:>14.2f} GB")
    print(f"highest speed at {bandwidth:.0f} GB/s: {bandwidth / total:.0f} tokens/s")


if __name__ == "__main__":
    main()
