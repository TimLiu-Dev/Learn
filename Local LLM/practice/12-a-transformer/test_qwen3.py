"""Test your code:     .venv/bin/python test_qwen3.py
Test the answer:    cd solution && ../.venv/bin/python ../test_qwen3.py"""
import sys
import unittest
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
sys.path.insert(0, str(Path.cwd()))
import qwen3  # noqa: E402
from weights import find_model, load  # noqa: E402

CONFIG = {"num_hidden_layers": 2, "num_attention_heads": 4, "num_key_value_heads": 2, "head_dim": 8, "rope_theta": 10000}


def small_model():
    """A model with random weights and the same shapes of names as the real one."""
    random = np.random.default_rng(0)
    w = {"embed_tokens": random.normal(size=(50, 16)), "norm": np.ones(16)}
    for i in range(2):
        for name, shape in {"self_attn.q_proj": (32, 16), "self_attn.k_proj": (16, 16), "self_attn.v_proj": (16, 16),
                            "self_attn.o_proj": (16, 32), "mlp.gate_proj": (24, 16), "mlp.up_proj": (24, 16),
                            "mlp.down_proj": (16, 24)}.items():
            w[f"layers.{i}.{name}"] = random.normal(size=shape) / 4
        for name, size in {"self_attn.q_norm": 8, "self_attn.k_norm": 8, "input_layernorm": 16,
                           "post_attention_layernorm": 16}.items():
            w[f"layers.{i}.{name}"] = np.ones(size)
    return w


class Parts(unittest.TestCase):
    def test_rotate_keeps_the_length(self):
        x = np.random.default_rng(1).normal(size=(2, 5, 8))
        y = qwen3.rotate(x, 10000)
        np.testing.assert_allclose(np.linalg.norm(y, axis=-1), np.linalg.norm(x, axis=-1), rtol=1e-4)
        np.testing.assert_allclose(y[:, 0], x[:, 0], rtol=1e-5, err_msg="token 0 must not be rotated")

    def test_rotate_knows_only_the_distance(self):
        a, b = np.random.default_rng(2).normal(size=(2, 8))
        y, z = (qwen3.rotate(np.tile(v, (1, 9, 1)), 10000)[0] for v in (a, b))
        self.assertAlmostEqual(y[3] @ z[1], y[7] @ z[5], places=4, msg="distance 2 must give the same score everywhere")

    def test_no_look_ahead(self):
        w, random = small_model(), np.random.default_rng(3)
        x = random.normal(size=(6, 16))
        before = qwen3.attention(x, w, 0, CONFIG)
        x[4:] += 1
        after = qwen3.attention(x, w, 0, CONFIG)
        self.assertEqual(before.shape, (6, 16))
        np.testing.assert_allclose(before[:4], after[:4], atol=1e-5, err_msg="a token saw a later token")
        self.assertFalse(np.allclose(before[4:], after[4:]))

    def test_mlp_gate(self):
        w = {"layers.0.mlp.gate_proj": np.array([[1.0]]), "layers.0.mlp.up_proj": np.array([[2.0]]),
             "layers.0.mlp.down_proj": np.array([[3.0]])}
        np.testing.assert_allclose(qwen3.mlp(np.array([[1.0]]), w, 0), [[0.731059 * 2 * 3]], rtol=1e-4)

    def test_forward_returns_one_score_per_token_of_the_vocabulary(self):
        scores = qwen3.forward([3, 1, 4], small_model(), CONFIG)
        self.assertEqual(scores.shape, (50,))


class RealModel(unittest.TestCase):
    def test_paris(self):
        folder = find_model()
        if not folder:
            self.skipTest("Qwen3-0.6B-4bit is not on this machine")
        config, w = load(folder)
        scores = qwen3.forward([785, 6722, 315, 9625, 374], w, config)  # "The capital of France is"
        self.assertEqual(int(scores.argmax()), 12095, "the best next token must be ' Paris'")


if __name__ == "__main__":
    unittest.main()
