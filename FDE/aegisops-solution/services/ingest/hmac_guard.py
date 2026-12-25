"""M1: prove that a webhook really came from the customer's system."""

from __future__ import annotations

import hashlib
import hmac


def verify_signature(
    secret: str, raw_body: bytes, timestamp: str, signature: str, now_s: int, max_age_s: int = 300
) -> str | None:
    """Return None when the webhook is genuine, otherwise a reason code.

    - The sender signs the bytes  "<timestamp>." + raw_body  with HMAC-SHA256
      and sends  "v1=" + the hex digest.
    - INVALID_TIMESTAMP: the timestamp is not 1 to 12 plain ASCII digits.
    - TIMESTAMP_TOO_OLD: it is more than max_age_s away from now_s, in either direction.
    - SIGNATURE_MISMATCH: the digest differs. Compare with hmac.compare_digest, which always takes the same time.
    """
    # >>> your part: M1
    if not (timestamp.isascii() and timestamp.isdigit() and len(timestamp) <= 12):
        return "INVALID_TIMESTAMP"
    if abs(now_s - int(timestamp)) > max_age_s:
        return "TIMESTAMP_TOO_OLD"
    digest = hmac.new(secret.encode(), timestamp.encode() + b"." + raw_body, hashlib.sha256).hexdigest()
    # Bytes, because compare_digest raises on non-ASCII text and the header is attacker-controlled.
    if not hmac.compare_digest(f"v1={digest}".encode(), signature.encode()):
        return "SIGNATURE_MISMATCH"
    return None
    # <<< end
