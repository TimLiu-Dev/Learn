"""SmolLM2-135M in PyTorch: your numpy program from Lesson 12, for another model and for the GPU.

    python smol.py "The capital of France is"
"""
import json
import sys
from pathlib import Path

import torch
import torch.nn.functional as F
from safetensors.torch import load_file

MODEL = "HuggingFaceTB/SmolLM2-135M-Instruct"
VERSION = "12fd25f77366fa6b3b4b768ec3050bf629380bac"  # one exact commit, so that nobody can change the file under you


def find_model():
    """The folder with the model. Downloads 0.27 GB the first time."""
    from huggingface_hub import snapshot_download
    return Path(snapshot_download(MODEL, revision=VERSION, allow_patterns=["*.json", "model.safetensors"]))


def best_device():
    """"cuda" on an NVIDIA machine, "mps" on a Mac, otherwise "cpu"."""
    return torch.accelerator.current_accelerator().type if torch.accelerator.is_available() else "cpu"


def load(folder, device="cpu", dtype=torch.float32):
    """Returns (config, weights). weights maps the names in the file to tensors."""
    config = json.loads((folder / "config.json").read_text())
    weights = load_file(folder / "model.safetensors")  # reads the format that you saw in weights.py, Lesson 12
    # TODO: return the config, and a dict with the same names. Move every tensor: tensor.to(device, dtype)
    raise NotImplementedError("load")


def norm(x, scale, config):
    return F.rms_norm(x, (x.shape[-1],), scale, config["rms_norm_eps"])


def rotate(x, theta):
    """RoPE, as in Lesson 12. x has the shape (heads, tokens, size). This one is complete: use it as an example.

    What changed from numpy: `np.arange` became `torch.arange` with a device, or the new numbers would be in the
    memory of the processor while x is on the GPU. `np.concatenate(axis=...)` became `torch.cat(dim=...)`.
    """
    tokens, size = x.shape[-2:]
    speed = theta ** (-torch.arange(0, size, 2, device=x.device) / size)
    angle = torch.arange(tokens, device=x.device)[:, None] * speed
    cos, sin = angle.cos().to(x.dtype), angle.sin().to(x.dtype)
    a, b = x.chunk(2, dim=-1)
    return torch.cat([a * cos - b * sin, a * sin + b * cos], dim=-1)


def attention(x, w, name, config):
    """x has the shape (tokens, 576). name is for example "model.layers.0.self_attn"."""
    tokens, heads, kv_heads = len(x), config["num_attention_heads"], config["num_key_value_heads"]
    size = config["hidden_size"] // heads
    # TODO, the same path as in Lesson 12:
    # 1. q, k, v:  x @ w[f"{name}.q_proj.weight"].T   then .view(tokens, -1, size).transpose(0, 1)
    #    This model has no norm for q and k. That is one of its differences from Qwen3.
    # 2. rotate q and k with config["rope_theta"].
    # 3. 9 query heads, 3 heads for keys and values:  k.repeat_interleave(heads // kv_heads, dim=0), the same for v
    # 4. Mask, softmax and mixing are one call:  F.scaled_dot_product_attention(q, k, v, is_causal=True)
    # 5. Join the heads:  .transpose(0, 1).reshape(tokens, -1)   then multiply with o_proj, also turned with .T
    raise NotImplementedError("attention")


def mlp(x, w, name):
    """name is for example "model.layers.0.mlp". F.silu(a) is ready to use."""
    raise NotImplementedError("mlp")


def forward(ids, w, config, steps=None):
    """Scores for every position: (tokens, 49152)."""
    x = w["model.embed_tokens.weight"][ids]
    if steps is not None:
        steps.append(x)
    for i in range(config["num_hidden_layers"]):
        layer = f"model.layers.{i}"
        # TODO: two residual additions. The scales of the norms are
        # w[f"{layer}.input_layernorm.weight"] and w[f"{layer}.post_attention_layernorm.weight"].
        raise NotImplementedError("forward")
        if steps is not None:  # compare.py looks at these
            steps.append(x)
    # This model has no matrix for the output: it uses the embedding again.
    return norm(x, w["model.norm.weight"], config) @ w["model.embed_tokens.weight"].T


@torch.inference_mode()
def main(text):
    from tokenizers import Tokenizer
    folder, device = find_model(), best_device()
    config, w = load(folder, device, torch.float16 if device != "cpu" else torch.float32)
    tokenizer = Tokenizer.from_file(str(folder / "tokenizer.json"))
    ids = torch.tensor(tokenizer.encode(text).ids, device=device)
    shares = forward(ids, w, config)[-1].float().softmax(dim=-1)
    for share, token in zip(*shares.topk(5)):
        print(f"{share:6.1%}  {tokenizer.decode([int(token)])!r}")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "The capital of France is")
