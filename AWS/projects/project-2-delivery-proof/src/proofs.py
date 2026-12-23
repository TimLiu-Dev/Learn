"""Decision logic for Delivery Proof. No AWS calls here, so every rule is testable without an account."""

from __future__ import annotations

MAX_BYTES = 5 * 1024 * 1024
ALLOWED_TYPES = ("image/jpeg", "image/png")


def validate_request(body: dict) -> dict:
    """Check the JSON body of POST /proofs. Return only the known fields. Raise ValueError if bad.

    orderId: non-empty string. contentType: one of ALLOWED_TYPES. sizeBytes: int from 1 to MAX_BYTES.
    """
    raise NotImplementedError("TODO 1")


def detect_type(first_bytes: bytes) -> str | None:
    """Return the real type from the file's first bytes, or None.

    JPEG starts with FF D8 FF. PNG starts with 89 50 4E 47 0D 0A 1A 0A.
    A client can claim any contentType, so the upload itself is the only evidence.
    """
    raise NotImplementedError("TODO 2")


def keys_from_message(message_body: str) -> list[str]:
    """Return the object keys in one SQS message that carries an S3 event notification.

    Two traps: S3 URL-encodes keys (a space arrives as "+"), and it sends one
    {"Event": "s3:TestEvent"} message with no "Records" when you first connect the queue.
    """
    raise NotImplementedError("TODO 3")


def process_batch(event: dict, handle_key) -> dict:
    """Call handle_key(key) for every key. Return the Lambda partial batch response.

    One failing message must not make SQS redeliver the messages that worked.
    """
    raise NotImplementedError("TODO 4")


def view_for(item: dict | None, owner: str) -> dict | None:
    """Return the public view of a stored proof, or None if it is missing OR belongs to someone else.

    The public view has only proofId, orderId and status.
    """
    raise NotImplementedError("TODO 5")
