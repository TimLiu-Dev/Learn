#!/usr/bin/env python3
"""Compare llama-bench results for your own work.

    python bench.py data/flash-next-vulkan.json data/flash-next-rocm.json

Make your own files on the Z13, one for each backend:
    llama-bench -m MODEL.gguf -p 4096 -n 128 -d 0,16384,32768 -r 5 -fa 1 -o json > data/my-vulkan.json
"""
import json
import pathlib
import statistics
import sys

# Change these numbers to your own work. in_context: tokens that the server already has in its cache.
WORK = {
    "short chat": {"in_context": 0, "read": 500, "write": 500},
    "step of an agent": {"in_context": 32768, "read": 4000, "write": 300},
}


def load(path):
    data = pathlib.Path(path).read_bytes()
    text = data.decode("utf-16" if data[:2] in (b"\xff\xfe", b"\xfe\xff") else "utf-8-sig")  # older PowerShell writes UTF-16
    return json.loads(text)


def speed(records, kind, depth):
    """Median speed. kind is "read" or "write"."""
    fits = [r for r in records if r["n_depth"] == depth and (r["n_gen"] == 0) == (kind == "read")]
    if not fits:
        raise SystemExit(f"No {kind} test with -d {depth} in this file")
    return statistics.median(max(fits, key=lambda r: r["n_prompt"])["samples_ts"])


def main(paths):
    files = {pathlib.Path(p).stem: load(p) for p in paths}
    for name, records in files.items():
        first = records[0]
        print(f"\n{name}: {first['model_filename']}, {first['backends']}, build {first['build_number']}, ubatch {first['n_ubatch']}")
        print("   in context      reading      writing")
        for depth in sorted({r["n_depth"] for r in records}):
            print(f"{depth:>13,}{speed(records, 'read', depth):>9.0f} t/s{speed(records, 'write', depth):>9.1f} t/s")
        shaky = [r for r in records if r["stddev_ts"] > 0.05 * r["avg_ts"]]
        if shaky:
            print(f"   CAREFUL: {len(shaky)} tests change by more than 5% between runs. Heat, or another program?")
    if len({r["model_filename"] for records in files.values() for r in records}) > 1:
        raise SystemExit("\nDifferent model files. Compare backends only with the same file.")
    print()
    for work, w in WORK.items():
        times = sorted((w["read"] / speed(r, "read", w["in_context"]) + w["write"] / speed(r, "write", w["in_context"]), n) for n, r in files.items())
        tie = len(times) > 1 and times[1][0] - times[0][0] < 0.05 * times[0][0]
        print(f"{work}: " + ", ".join(f"{n} {t:.1f} s" for t, n in times) + ("   -> tie" if tie else f"   -> {times[0][1]}"))


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    main(sys.argv[1:])
