"""Lessons L10 and L17: export the L01 model to ExecuTorch, as FP32 and as INT8, and compare.

Run train_digits.py first, then:  python export_digits.py
Makes: digits_fp32.pte and digits_int8.pte (CPU / XNNPACK, they run on any arm64 Android phone)
"""
import os

import torch
from executorch.backends.xnnpack.partition.xnnpack_partitioner import XnnpackPartitioner
from executorch.backends.xnnpack.quantizer.xnnpack_quantizer import (
    XNNPACKQuantizer,
    get_symmetric_quantization_config,
)
from executorch.exir import to_edge_transform_and_lower
from executorch.runtime import Runtime
from torchao.quantization.pt2e.quantize_pt2e import convert_pt2e, prepare_pt2e

from train_digits import DigitNet


def save_pte(model, example, path):
    program = to_edge_transform_and_lower(
        torch.export.export(model, example), partitioner=[XnnpackPartitioner()]
    ).to_executorch()
    with open(path, "wb") as f:
        f.write(program.buffer)


def test_accuracy(path, x, y):
    """Runs the exported FILE, not the PyTorch model. This is the artifact you would ship."""
    method = Runtime.get().load_program(path).load_method("forward")
    hits = sum(int(method.execute([x[i:i + 1]])[0].argmax() == y[i]) for i in range(len(y)))
    return hits / len(y)


def main():
    model = DigitNet()
    model.load_state_dict(torch.load("digits.pt"))
    model.eval()
    saved = torch.load("digits_test.pt")
    example = (saved["x"][:1],)

    save_pte(model, example, "digits_fp32.pte")

    # Post-training quantization: insert observers, show real samples, convert to INT8.
    quantizer = XNNPACKQuantizer().set_global(get_symmetric_quantization_config())
    prepared = prepare_pt2e(torch.export.export(model, example).module(), quantizer)
    for i in range(len(saved["calib"])):
        prepared(saved["calib"][i:i + 1])
    save_pte(convert_pt2e(prepared), example, "digits_int8.pte")

    for path in ("digits_fp32.pte", "digits_int8.pte"):
        score = test_accuracy(path, saved["x"], saved["y"])
        print(f"{path}: {os.path.getsize(path):6d} bytes, test accuracy {score:.3f}")


if __name__ == "__main__":
    main()
