#!/usr/bin/env python3
"""Look at the real KV cache of oMLX. It reads only the headers of the cache files and changes nothing.

    python3.11 read_cache_files.py                 the cache in ~/.omlx/cache
    python3.11 read_cache_files.py OTHER_FOLDER

oMLX writes the KV cache to the SSD in blocks, one safetensors file per block. The header of each
file lists every stored tensor with its shape. So you can count the bytes per token yourself.
"""
import json
import struct
import sys
from collections import Counter
from math import prod
from pathlib import Path

SIZE = {"BF16": 2, "F16": 2, "F32": 4, "I32": 4, "I64": 8, "U32": 4, "U8": 1}


def read_header(path):
    with open(path, "rb") as file:
        length = struct.unpack("<Q", file.read(8))[0]
        return json.loads(file.read(length))


def main():
    folder = Path(sys.argv[1] if len(sys.argv) > 1 else "~/.omlx/cache").expanduser()
    newest = {}
    for path in folder.glob("[0-9a-f]/*.safetensors"):
        try:
            header = read_header(path)
        except (OSError, ValueError, struct.error):
            continue  # another program is writing this file, or deleted it
        info = header.pop("__metadata__", {})
        model, tokens = info.get("model_name", "").split("/")[-1], int(info.get("token_count") or 0)
        if model and tokens > newest.get(model, (0,))[0]:
            newest[model] = (tokens, header)
    if not newest:
        sys.exit(f"No cache files in {folder}. Send a prompt to the server first.")
    for model, (tokens, header) in sorted(newest.items()):
        shapes = Counter((tuple(t["shape"]), t["dtype"]) for t in header.values() if prod(t["shape"]) > 1)
        grows = sum(n * prod(shape) * SIZE[kind] for (shape, kind), n in shapes.items() if tokens in shape)
        print(f"\n{model}: a block of {tokens} tokens")
        for (shape, kind), n in shapes.items():
            print(f"  {n:>3} tensors {shape} {kind}")
        print(f"  {grows / tokens:,.0f} bytes per token")


if __name__ == "__main__":
    main()
