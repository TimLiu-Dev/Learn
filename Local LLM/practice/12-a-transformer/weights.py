"""Loads Qwen3-0.6B into numpy. You do not need to change this file, but read it once.

The model file holds two kinds of numbers. Small tensors are bf16. The large matrices are
quantized to 4 bits (Lesson 6): each group of 64 numbers has its own scale and bias, and
    weight = scale * number + bias
Here we turn everything back into normal numbers, so numpy can use it.
"""
import json
import os
import struct
from pathlib import Path

import numpy as np

NAME = "models--mlx-community--Qwen3-0.6B-4bit"


def find_model():
    """The folder with model.safetensors. Set MODEL_DIR if the model is somewhere else."""
    if os.environ.get("MODEL_DIR"):
        return Path(os.environ["MODEL_DIR"]).expanduser()
    home = Path(os.environ.get("HF_HOME", "~/.cache/huggingface")).expanduser()
    found = sorted((home / "hub" / NAME / "snapshots").glob("*/model.safetensors"))
    return found[-1].parent if found else None


def load(folder):
    """Returns (config, weights). weights maps a name such as 'layers.0.self_attn.q_proj' to a matrix."""
    config = json.loads((folder / "config.json").read_text())
    raw = (folder / "model.safetensors").read_bytes()
    # A safetensors file: 8 bytes with the length of the header, the header as JSON, then all numbers.
    header_size = struct.unpack("<Q", raw[:8])[0]
    header = json.loads(raw[8:8 + header_size])
    header.pop("__metadata__", None)

    def tensor(name):
        info = header[name]
        start, end = info["data_offsets"]
        data = raw[8 + header_size + start:8 + header_size + end]
        if info["dtype"] == "BF16":  # the upper half of a normal 32-bit number
            numbers = (np.frombuffer(data, np.uint16).astype(np.uint32) << 16).view(np.float32)
        else:
            numbers = np.frombuffer(data, np.uint32)
        return numbers.reshape(info["shape"])

    def dequantize(name):
        packed = tensor(f"{name}.weight")  # eight 4-bit numbers in every 32-bit number
        small = (packed[..., None] >> np.arange(0, 32, 4, dtype=np.uint32)) & 15
        groups = small.reshape(packed.shape[0], -1, config["quantization"]["group_size"]).astype(np.float32)
        full = tensor(f"{name}.scales")[..., None] * groups + tensor(f"{name}.biases")[..., None]
        return full.reshape(packed.shape[0], -1)

    weights = {}
    for name in header:
        if name.endswith(".weight"):
            name = name.removesuffix(".weight")
            short = name.removeprefix("model.")
            weights[short] = dequantize(name) if f"{name}.scales" in header else tensor(f"{name}.weight")
    return config, weights
