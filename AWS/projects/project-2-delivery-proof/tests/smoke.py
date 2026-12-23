"""End-to-end check of YOUR deployed API. Usage: API_URL=https://... TOKEN=... [TOKEN_B=...] python3 tests/smoke.py"""

import json
import os
import sys
import time
import urllib.error
import urllib.request

API = os.environ["API_URL"].rstrip("/")
TOKEN = os.environ["TOKEN"]
TOKEN_B = os.environ.get("TOKEN_B")


def call(method, url, token=None, data=None, content_type="application/json"):
    headers = {"content-type": content_type} if data is not None else {}
    if token:
        headers["authorization"] = f"Bearer {token}"
    request = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=15) as response:
            return response.status, response.read()
    except urllib.error.HTTPError as err:
        return err.code, err.read()


def check(name, ok, detail=""):
    print(("PASS " if ok else "FAIL ") + name + (f"  ({detail})" if not ok else ""))
    if not ok:
        sys.exit(1)


def create(size, content_type="image/jpeg", token=TOKEN):
    body = {"orderId": "smoke-1", "contentType": content_type, "sizeBytes": size}
    return call("POST", f"{API}/proofs", token, json.dumps(body).encode())


def upload_and_wait(data, expected):
    status, raw = create(len(data))
    check("create returns 201", status == 201, f"got {status}: {raw[:200]}")
    proof = json.loads(raw)
    status, raw = call("PUT", proof["uploadUrl"], data=data, content_type="image/jpeg")
    check("upload goes straight to S3", status == 200, f"got {status}: {raw[:200]}")
    current = None
    for _ in range(30):
        status, raw = call("GET", f"{API}/proofs/{proof['proofId']}", TOKEN)
        current = json.loads(raw).get("status") if status == 200 else status
        if current == expected:
            break
        time.sleep(1)
    check(f"proof becomes {expected}", current == expected, f"still {current} after 30 s")
    return proof


status, _ = call("GET", f"{API}/proofs/anything")
check("no token returns 401", status == 401, f"got {status}")
status, _ = create(50_000_000)
check("oversized request returns 400", status == 400, f"got {status}")
proof = upload_and_wait(b"\xff\xd8\xff\xe0" + b"0" * 2000, "READY")
upload_and_wait(b"<html>not a photo</html>", "REJECTED")

status, raw = create(100)
status, _ = call("PUT", json.loads(raw)["uploadUrl"], data=b"\xff\xd8\xff" + b"0" * 5000, content_type="image/jpeg")
check("S3 refuses a file larger than declared", status == 403, f"got {status}")

if TOKEN_B:
    status, _ = call("GET", f"{API}/proofs/{proof['proofId']}", TOKEN_B)
    check("another user gets 404, not 403", status == 404, f"got {status}")
else:
    print("SKIP another user gets 404 (set TOKEN_B to run it)")
print("All checks passed.")
