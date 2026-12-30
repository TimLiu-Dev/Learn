"""Tokens per second, watts, and the electricity for one million tokens, on a MacBook. No administrator rights needed.

    python practice/51-decision/power.py --model Qwen4-35B-A3B-oQ8e-mtp --parallel 8 --kwh 0.19

The Mac updates its power sensor only about once a minute, so this test runs for two minutes under full load.
Close other programs first. The number is for the complete laptop with its screen, without the loss in the charger.
"""
import argparse
import json
import os
import plistlib
import subprocess
import threading
import time
import urllib.request


def watts():
    out = subprocess.run(["ioreg", "-rn", "AppleSmartBattery", "-a"], capture_output=True, check=True).stdout
    return plistlib.loads(out)[0]["PowerTelemetryData"]["SystemLoad"] / 1000


def ask(url, model, number):
    body = {"model": model, "max_tokens": 600, "messages": [{"role": "user", "content": f"Write long story number {number} about a lighthouse keeper."}]}
    request = urllib.request.Request(f"{url}/chat/completions", json.dumps(body).encode(), {"Content-Type": "application/json", "Authorization": f"Bearer {os.environ.get('LLM_KEY', '')}"})
    return json.load(urllib.request.urlopen(request, timeout=300))["usage"]["completion_tokens"]


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--url", default="http://localhost:8000/v1")
    parser.add_argument("--model", required=True)
    parser.add_argument("--parallel", type=int, default=8)
    parser.add_argument("--seconds", type=int, default=120)
    parser.add_argument("--kwh", type=float, default=0.19, help="price of one kWh")
    a = parser.parse_args()
    tokens, start = [], time.monotonic()

    def user(first):
        number = first
        while time.monotonic() - start < a.seconds:
            tokens.append(ask(a.url, a.model, number))
            number += a.parallel

    users = [threading.Thread(target=user, args=(i,)) for i in range(a.parallel)]
    for u in users:
        u.start()
    before, readings = watts(), []
    while any(u.is_alive() for u in users):
        now = watts()
        if now != before:
            readings.append(now)
            before = now
        time.sleep(1)
    speed = sum(tokens) / (time.monotonic() - start)
    print(f"{speed:.0f} tokens/s with {a.parallel} parallel requests. New power readings: {readings}")
    if readings:
        kwh = readings[-1] / 1000 * 1e6 / speed / 3600
        print(f"One million tokens: {1e6 / speed / 3600:.1f} hours, {kwh:.3f} kWh, {kwh * a.kwh:.3f} of your money")
