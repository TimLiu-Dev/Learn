"""Test your code:     python3.11 test_kv.py
Test the answer:    cd solution && python3.11 ../test_kv.py"""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path.cwd()))
from kv import kinds_of_layers, kv_bytes  # noqa: E402

# Copied from the config.json files on the Mac.
SMALL_QWEN = {"num_hidden_layers": 28, "num_key_value_heads": 8, "head_dim": 128, "sliding_window": None}
GEMMA = {"num_hidden_layers": 60, "num_key_value_heads": 16, "head_dim": 256, "num_global_key_value_heads": 4,
         "global_head_dim": 512, "sliding_window": 1024,
         "layer_types": (["sliding_attention"] * 5 + ["full_attention"]) * 10}
QWEN4 = {"num_hidden_layers": 40, "num_key_value_heads": 2, "head_dim": 256, "linear_num_value_heads": 32,
         "linear_key_head_dim": 128, "linear_value_head_dim": 128,
         "layer_types": (["linear_attention"] * 3 + ["full_attention"]) * 10}
INKLING = {"num_hidden_layers": 24, "num_key_value_heads": 8, "head_dim": 128, "sliding_window_size": 1024,
           "local_layer_ids": [i for i in range(24) if i % 6 != 5],
           "loop_config": {"core_start": 6, "core_end": 18, "num_passes": 3}}


class KV(unittest.TestCase):
    def test_only_full_attention(self):
        self.assertEqual(kv_bytes(SMALL_QWEN, 1000), 114_688_000)

    def test_gemma(self):
        self.assertEqual(kv_bytes(GEMMA, 100), 90_112_000, "a short chat does not fill the window")
        self.assertEqual(kv_bytes(GEMMA, 100_000), 9_030_860_800)

    def test_qwen4(self):
        self.assertEqual(kv_bytes(QWEN4, 100_000), 2_110_914_560)

    def test_loops(self):
        kinds = kinds_of_layers(INKLING)
        self.assertEqual(len(kinds), 48, "24 layers, but the 12 in the middle run three times")
        self.assertEqual(kinds.count("full_attention"), 8)
        self.assertEqual(kv_bytes(INKLING, 100_000), 3_444_572_160)


if __name__ == "__main__":
    unittest.main()
