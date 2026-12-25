"""Send one signed order to the running API, as the customer's system would. Given to you.

uv run --env-file .env python -m devtools.send_webhook '{"erp_ref": "A-1", "gross_usd": "$50", "modified_epoch_ms": 1}'
"""

import hashlib
import hmac
import os
import sys
import time

import httpx

body = sys.argv[1].encode()
timestamp = str(int(time.time()))
secret = os.environ["AEGIS_WEBHOOK_SECRET_ACME"].encode()
signature = "v1=" + hmac.new(secret, timestamp.encode() + b"." + body, hashlib.sha256).hexdigest()
response = httpx.post(
    "http://localhost:8000/v1/webhooks/acme_logistics",
    content=body,
    headers={"X-Webhook-Timestamp": timestamp, "X-Webhook-Signature": signature},
)
print(response.status_code, response.text)
