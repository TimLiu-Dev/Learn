"""Who waits for whom: does the GPU wait for Python, or Python for the GPU?

    python gpu_time.py                 a table for texts of different length
    python gpu_time.py --profile 2048  what one pass does, and a trace file for the browser
"""
import argparse
import statistics
import sys
import time
from pathlib import Path

import torch

sys.path.insert(0, str(Path.cwd()))
from smol import best_device, find_model, forward, load  # noqa: E402


def launch_and_done(work, wait, times=15):
    """Median milliseconds until work() returns, and until the GPU has finished it."""
    launch, done = [], []
    for i in range(times + 3):
        wait()  # nothing old may be in the queue when the clock starts
        start = time.perf_counter()
        work()
        launched = time.perf_counter()
        wait()
        finished = time.perf_counter()
        if i >= 3:  # the first runs prepare things that later runs reuse
            launch.append((launched - start) * 1000)
            done.append((finished - start) * 1000)
    return statistics.median(launch), statistics.median(done)


def verdict(launch, done):
    """"GPU waits" if launching needs more than 80% of the complete time, "GPU works" if less than 50%, else "mixed"."""
    share = launch / done
    return "GPU waits" if share > 0.8 else "GPU works" if share < 0.5 else "mixed"


def random_ids(tokens, config, device):
    return torch.randint(0, config["vocab_size"], (tokens,), device=device)


def profile_one(tokens, w, config, device):
    from torch.profiler import ProfilerActivity, profile, record_function
    ids = random_ids(tokens, config, device)
    for _ in range(3):
        int(forward(ids, w, config)[-1].argmax())
    # On a Mac the profiler sees only the processor. On NVIDIA it also records every kernel on the GPU.
    activities = [ProfilerActivity.CPU] + ([ProfilerActivity.CUDA] if device == "cuda" else [])
    with profile(activities=activities) as prof:
        with record_function("1. launch the work"):
            scores = forward(ids, w, config)
        with record_function("2. read the answer"):
            int(scores[-1].argmax())
    print(prof.key_averages().table(sort_by="self_cpu_time_total", row_limit=8, max_name_column_width=30))
    prof.export_chrome_trace("trace.json")
    print("To see it as a picture, open trace.json on https://ui.perfetto.dev")


@torch.inference_mode()
def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--profile", type=int, metavar="TOKENS")
    parser.add_argument("--dtype", choices=["float32", "bfloat16", "float16"], default="float16")
    args = parser.parse_args()
    device = best_device()
    if device == "cpu":
        sys.exit("PyTorch found no GPU here, so there is nothing to wait for.")
    config, w = load(find_model(), device, getattr(torch, args.dtype))
    if args.profile:
        return profile_one(args.profile, w, config, device)
    print(f"{device}, {args.dtype}, median of 15 passes\ntokens   launch     done")
    for tokens in (8, 64, 512, 1024, 2048, 4096):
        ids = random_ids(tokens, config, device)
        launch, done = launch_and_done(lambda: forward(ids, w, config), torch.accelerator.synchronize)
        print(f"{tokens:6} {launch:6.1f} ms {done:6.1f} ms   {verdict(launch, done)}")


if __name__ == "__main__":
    main()
