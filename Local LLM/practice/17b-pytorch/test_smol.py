"""Test your code:     python test_smol.py
Test the answer:    cd solution && python ../test_smol.py

The tests build a small random model with the `transformers` library and compare your numbers with it.
They need no download and no GPU."""
import json
import sys
import tempfile
import time
import unittest
from pathlib import Path

import torch

sys.path.insert(0, str(Path.cwd()))
import gpu_time  # noqa: E402
import smol  # noqa: E402
from safetensors.torch import save_file  # noqa: E402
from transformers import LlamaConfig, LlamaForCausalLM  # noqa: E402

CONFIG = {"hidden_size": 48, "intermediate_size": 80, "num_hidden_layers": 2, "num_attention_heads": 6,
          "num_key_value_heads": 2, "vocab_size": 90, "rms_norm_eps": 1e-5, "rope_theta": 100000}
IDS = torch.tensor([3, 14, 15, 9, 26, 5, 35, 89, 7])


def small_model():
    """(reference model, weights with the names of a real file)"""
    torch.manual_seed(0)
    values = {k: v for k, v in CONFIG.items() if k != "rope_theta"}
    model = LlamaForCausalLM(LlamaConfig(**values, rope_parameters={"rope_type": "default", "rope_theta": CONFIG["rope_theta"]},
                                         tie_word_embeddings=True, initializer_range=0.3)).eval()
    return model, {k: v for k, v in model.state_dict().items() if k != "lm_head.weight"}


class Port(unittest.TestCase):
    def setUp(self):
        self.model, self.w = small_model()

    def same(self, mine, right, what):
        self.assertEqual(tuple(mine.shape), tuple(right.shape), f"{what}: wrong shape")
        largest = float((mine - right).abs().max())
        self.assertLess(largest, 1e-3, f"{what}: the largest difference is {largest:.4f}")

    def test_1_load(self):
        with tempfile.TemporaryDirectory() as folder:
            folder = Path(folder)
            (folder / "config.json").write_text(json.dumps(CONFIG))
            save_file({"model.norm.weight": torch.ones(4, dtype=torch.bfloat16)}, folder / "model.safetensors")
            config, w = smol.load(folder, "cpu", torch.float32)
            self.assertEqual(config, CONFIG)
            self.assertEqual(w["model.norm.weight"].dtype, torch.float32, "the numbers in the file have 16 bits, change them")

    @torch.inference_mode()
    def test_2_mlp(self):
        x = torch.randn(5, 48)
        self.same(smol.mlp(x, self.w, "model.layers.1.mlp"), self.model.model.layers[1].mlp(x), "mlp")

    @torch.inference_mode()
    def test_3_first_layer_and_scores(self):
        steps = []
        scores = smol.forward(IDS, self.w, CONFIG, steps)
        out = self.model(IDS[None], output_hidden_states=True)
        self.assertEqual(len(steps), 3, "steps must hold the embedding and x after each of the 2 layers")
        self.same(steps[1], out.hidden_states[1][0], "x after layer 0")
        self.same(scores, out.logits[0], "scores")

    @torch.inference_mode()
    def test_4_no_look_ahead(self):
        before = smol.forward(IDS, self.w, CONFIG)
        changed = IDS.clone()
        changed[-1] = 1
        self.same(smol.forward(changed, self.w, CONFIG)[:-1], before[:-1], "a token saw a later token")


class FakeGPU:
    """launch() returns at once, wait() returns when the work is finished. Like a real GPU, but with known times."""
    def __init__(self, launch, work):
        self.launch_time, self.work, self.ready, self.calls = launch, work, 0, 0

    def launch(self):
        self.calls += 1
        time.sleep(self.launch_time)
        slow = 5 if self.calls <= 3 else 1  # the first runs are slow
        self.ready = max(self.ready, time.perf_counter()) + self.work * slow

    def wait(self):
        time.sleep(max(0, self.ready - time.perf_counter()))


class Clock(unittest.TestCase):
    def test_5_launch_and_done(self):
        gpu = FakeGPU(launch=0.002, work=0.020)
        gpu.launch()  # old work in the queue
        launch, done = gpu_time.launch_and_done(gpu.launch, gpu.wait, times=5)
        self.assertEqual(gpu.calls, 9, "expected 3 runs to prepare and 5 to measure")
        self.assertTrue(1.5 < launch < 9, f"launch: expected about 2 ms, got {launch:.1f}")
        self.assertTrue(20 < done < 35, f"done: expected about 22 ms, got {done:.1f}")

    def test_6_verdict(self):
        self.assertEqual(gpu_time.verdict(6.4, 6.7), "GPU waits")
        self.assertEqual(gpu_time.verdict(6.6, 19.5), "GPU works")
        self.assertEqual(gpu_time.verdict(6, 10), "mixed")


if __name__ == "__main__":
    unittest.main()
