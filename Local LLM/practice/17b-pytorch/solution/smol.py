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
    weights = load_file(folder / "model.safetensors")
    return config, {name: tensor.to(device, dtype) for name, tensor in weights.items()}


def norm(x, scale, config):
    return F.rms_norm(x, (x.shape[-1],), scale, config["rms_norm_eps"])


def angles(x, size, theta):
    """cos and sin for every token and every pair. Step 5 of the task: this runs once, not in every layer."""
    speed = theta ** (-torch.arange(0, size, 2, device=x.device) / size)
    angle = torch.arange(len(x), device=x.device)[:, None] * speed
    return angle.cos().to(x.dtype), angle.sin().to(x.dtype)


def rotate(x, cos, sin):
    """RoPE, as in Lesson 12. x has the shape (heads, tokens, size)."""
    a, b = x.chunk(2, dim=-1)
    return torch.cat([a * cos - b * sin, a * sin + b * cos], dim=-1)


def attention(x, w, name, config, cos, sin):
    tokens, heads, kv_heads = len(x), config["num_attention_heads"], config["num_key_value_heads"]
    size = config["hidden_size"] // heads

    def split(part):
        return (x @ w[f"{name}.{part}.weight"].T).view(tokens, -1, size).transpose(0, 1)

    q, k, v = split("q_proj"), split("k_proj"), split("v_proj")
    q, k = rotate(q, cos, sin), rotate(k, cos, sin)
    k, v = (t.repeat_interleave(heads // kv_heads, dim=0) for t in (k, v))
    mixed = F.scaled_dot_product_attention(q, k, v, is_causal=True)
    return mixed.transpose(0, 1).reshape(tokens, -1) @ w[f"{name}.o_proj.weight"].T


def mlp(x, w, name):
    gate = F.silu(x @ w[f"{name}.gate_proj.weight"].T)
    return (gate * (x @ w[f"{name}.up_proj.weight"].T)) @ w[f"{name}.down_proj.weight"].T


def forward(ids, w, config, steps=None):
    x = w["model.embed_tokens.weight"][ids]
    cos, sin = angles(x, config["hidden_size"] // config["num_attention_heads"], config["rope_theta"])
    if steps is not None:
        steps.append(x)
    for i in range(config["num_hidden_layers"]):
        layer = f"model.layers.{i}"
        x = x + attention(norm(x, w[f"{layer}.input_layernorm.weight"], config), w, f"{layer}.self_attn", config, cos, sin)
        x = x + mlp(norm(x, w[f"{layer}.post_attention_layernorm.weight"], config), w, f"{layer}.mlp")
        if steps is not None:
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
