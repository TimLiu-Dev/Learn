"""Test your code:     python3.11 test_anatomy.py
Test the answer:    cd solution && python3.11 ../test_anatomy.py"""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path.cwd()))
from anatomy import kind_of, passes, read_share  # noqa: E402


class Anatomy(unittest.TestCase):
    def test_kinds(self):
        for name, kind in {
            "language_model.model.layers.3.mlp.switch_mlp.up_proj.weight": "experts",
            "model.layers.7.mlp.experts.w13.scales": "experts",
            "language_model.model.layers.3.mlp.shared_expert.up_proj.weight": "always read",
            "language_model.model.layers.3.mlp.shared_experts.w1.weight": "always read",
            "language_model.model.layers.9.linear_attn.out_proj.weight": "always read",
            "language_model.lm_head.weight": "always read",
            "language_model.model.embed_tokens.weight": "embedding",
            "model.embed.weight": "embedding",
            "language_model.model.layers.2.ple.ple_embedding.ngram_embedding.shards.17.weight": "n-gram table",
            "mtp.layers.0.mlp.switch_mlp.up_proj.weight": "MTP",
            "language_model.mtp.layers.0.mlp.gate.weight": "MTP",
            "vision_tower.blocks.0.attn.qkv.weight": "vision and audio",
        }.items():
            self.assertEqual(kind_of(name), kind, name)

    def test_read_share(self):
        qwen, mistral = {"num_experts": 256, "num_experts_per_tok": 8}, {"n_routed_experts": 512, "num_experts_per_tok": 10}
        self.assertEqual(read_share("experts", qwen, False), 8 / 256)
        self.assertEqual(read_share("experts", mistral, False), 10 / 512)
        self.assertEqual(read_share("always read", qwen, False), 1)
        self.assertEqual(read_share("n-gram table", qwen, False), 0)
        self.assertEqual(read_share("embedding", qwen, False), 0)
        self.assertEqual(read_share("embedding", {}, True), 1, "tied: the table is also the last matrix")

    def test_passes(self):
        text = {"loop_config": {"core_start": 6, "core_end": 18, "num_passes": 3}}
        got = [passes(f"model.layers.{i}.mlp.experts.w2.weight", text) for i in (5, 6, 17, 18)]
        self.assertEqual(got, [1, 3, 3, 1])
        self.assertEqual(passes("lm_head.weight", text), 1)
        self.assertEqual(passes("model.layers.6.x.weight", {}), 1)


if __name__ == "__main__":
    unittest.main()
