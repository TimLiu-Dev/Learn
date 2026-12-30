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
    # TODO: return one of these: "vision and audio", "MTP", "n-gram table", "embedding", "experts", "always read".
    # Look at real names first: python3.11 anatomy.py MODEL_FOLDER names
    # Careful with the order: "mtp.layers.0.mlp.switch_mlp.up_proj.weight" belongs to MTP, not to the experts.
    raise NotImplementedError("kind_of")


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
    # TODO: 1 for "always read", active experts / all experts for "experts", 0 for tables, MTP and vision.
    # One exception: if tied is True, the embedding is used again at the end to score every token.
    # The number of experts is text["num_experts"] or text["n_routed_experts"], see config.json.
    raise NotImplementedError("read_share")


def passes(name, text):
    """How often does the model run the layer of this tensor for one token?"""
    # TODO: 1 for most models. If text has a "loop_config", the layers from core_start to core_end
    # (not included) run num_passes times. re.search(r"layers\.(\d+)\.", name) finds the layer number.
    raise NotImplementedError("passes")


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
