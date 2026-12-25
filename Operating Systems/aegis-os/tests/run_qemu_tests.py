#!/usr/bin/env python3
"""Headless QEMU smoke test: run the given QEMU command and wait for the pass marker."""
import os
import subprocess
import sys
import threading

# Each milestone prints its own marker: make test-qemu MARKER=M1_PASS
MARKER = os.environ.get("MARKER") or "AEGIS_BOOT_SELF_CHECK_PASS"
TIMEOUT_S = 20


def main() -> int:
    proc = subprocess.Popen(
        sys.argv[1:], stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT, text=True)
    # A kernel that hangs prints nothing more, so a timer has to end the read loop.
    timer = threading.Timer(TIMEOUT_S, proc.kill)
    timer.start()
    output = []
    passed = False
    for line in proc.stdout:
        output.append(line)
        if MARKER in line:
            passed = True
            break
        if "[PANIC]" in line:
            timer.cancel()
            timer = threading.Timer(1, proc.kill)  # leave time for the register dump
            timer.start()
    timer.cancel()
    proc.kill()
    proc.wait()
    print(f"{MARKER}: " + ("PASSED" if passed else "FAILED"))
    if not passed:
        print("".join(output))
    return 0 if passed else 1


if __name__ == "__main__":
    sys.exit(main())
