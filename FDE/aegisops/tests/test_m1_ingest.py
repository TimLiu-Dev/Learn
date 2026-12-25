import hashlib
import hmac
from decimal import Decimal

import pytest

from services.ingest.hmac_guard import verify_signature
from services.ingest.triage import Order, Quarantined, parse_amount, redact, triage_order

FIELDS = {"order_id": "erp_ref", "amount": "gross_usd", "status": "state", "updated_at_ms": "changed"}
GOOD = {"erp_ref": "A-1", "gross_usd": 10, "state": "paid", "changed": 1000}


def sign(body: bytes, timestamp: str = "1000", secret: str = "s3cret") -> str:
    return "v1=" + hmac.new(secret.encode(), timestamp.encode() + b"." + body, hashlib.sha256).hexdigest()


@pytest.mark.parametrize("now", [700, 1000, 1300])
def test_genuine_webhook_is_accepted_up_to_five_minutes_either_way(now):
    assert verify_signature("s3cret", b"{}", "1000", sign(b"{}"), now) is None


@pytest.mark.parametrize("now", [699, 1301])
def test_old_and_future_webhooks_are_rejected(now):
    assert verify_signature("s3cret", b"{}", "1000", sign(b"{}"), now) == "TIMESTAMP_TOO_OLD"


@pytest.mark.parametrize("timestamp", ["", "abc", "-1000", "²", "10.5", "١٠٠٠", "1" * 5000])
def test_odd_timestamps_are_rejected_without_a_crash(timestamp):
    assert verify_signature("s3cret", b"{}", timestamp, sign(b"{}"), 1000) == "INVALID_TIMESTAMP"


def test_changed_body_wrong_secret_and_odd_signatures_are_rejected():
    for body, signature in [
        (b'{"a": 1}', sign(b'{"a":1}')),  # same JSON, different bytes
        (b"{}", sign(b"{}", secret="other")),
        (b"{}", ""),
        (b"{}", "v1=é"),
        (b"{}", sign(b"{}", timestamp="1001")),
    ]:
        assert verify_signature("s3cret", body, "1000", signature, 1000) == "SIGNATURE_MISMATCH"


@pytest.mark.parametrize(
    ("value", "expected"),
    [
        (10, (Decimal(10), False)),
        (0.1, (Decimal("0.1"), False)),
        (" $1,240.50 ", (Decimal("1240.50"), True)),
        ("99.90", (Decimal("99.90"), False)),
    ],
)
def test_usable_amounts(value, expected):
    assert parse_amount(value) == expected


@pytest.mark.parametrize(
    "value",
    [
        None,
        True,
        "",
        "  ",
        "abc",
        0,
        -5,
        "-5",
        float("nan"),
        float("inf"),
        "1.005",
        "1e30",
        [1],
        "99,90",
        "1.240,50",
    ],
)
def test_unusable_amounts(value):
    assert parse_amount(value)[0] is None


def test_clean_record_becomes_an_order():
    order = triage_order(GOOD | {"erp_ref": " A-1 "}, FIELDS)
    assert order == Order("A-1", None, Decimal(10), "paid", 1000, [])


def test_repairs_are_reported_as_warnings():
    order = triage_order(GOOD | {"gross_usd": "$10", "state": " "}, FIELDS)
    assert isinstance(order, Order)
    assert order.status == "pending"
    assert sorted(order.warnings) == ["AMOUNT_CLEANED", "STATUS_DEFAULTED"]
    assert triage_order(GOOD | {"state": " Shipped "}, FIELDS).status == "shipped"


@pytest.mark.parametrize(
    ("raw", "reason"),
    [
        (["not", "an", "object"], "NOT_AN_OBJECT"),
        (None, "NOT_AN_OBJECT"),
        (GOOD | {"erp_ref": "  "}, "MISSING_ORDER_ID"),
        (GOOD | {"erp_ref": 17}, "MISSING_ORDER_ID"),
        (GOOD | {"erp_ref": "A\x00"}, "MISSING_ORDER_ID"),
        (GOOD | {"gross_usd": "free"}, "INVALID_AMOUNT"),
        (GOOD | {"state": "teleported"}, "UNKNOWN_STATUS"),
        (GOOD | {"state": 5}, "UNKNOWN_STATUS"),
        (GOOD | {"changed": None}, "INVALID_TIMESTAMP"),
        (GOOD | {"changed": 0}, "INVALID_TIMESTAMP"),
        (GOOD | {"changed": 1_790_000_000_000_000}, "INVALID_TIMESTAMP"),  # microseconds
        (GOOD | {"changed": True}, "INVALID_TIMESTAMP"),
        (GOOD | {"changed": float("nan")}, "INVALID_TIMESTAMP"),
    ],
)
def test_unusable_records_are_quarantined_with_a_reason(raw, reason):
    result = triage_order(raw, FIELDS)
    assert isinstance(result, Quarantined)
    assert result.reason_code == reason


def test_summary_contains_no_personal_data():
    note = "Call ana@acme.io, SSN 123-45-6789"
    result = triage_order(GOOD | {"gross_usd": -1, "note": note, "phone": "555-0100"}, FIELDS)
    assert result.safe_summary == "Call [EMAIL], SSN [SSN]" == redact(note)


def test_signature_comparison_takes_constant_time(monkeypatch):
    calls, real = [], hmac.compare_digest
    monkeypatch.setattr(hmac, "compare_digest", lambda a, b: calls.append(a) or real(a, b))
    verify_signature("s3cret", b"{}", "1000", sign(b"{}"), 1000)
    assert calls, "use hmac.compare_digest"


def test_summary_without_a_note_is_only_the_reason():
    result = triage_order(GOOD | {"gross_usd": -1, "phone": "555-0100"}, FIELDS)
    assert result.safe_summary == "INVALID_AMOUNT"


def test_account_ref_is_optional():
    fields = FIELDS | {"account_ref": "customer"}
    assert triage_order(GOOD | {"customer": "C-1"}, fields).account_ref == "C-1"
    for odd in (None, 7, {"id": 1}, "C\x00"):
        assert triage_order(GOOD | {"customer": odd}, fields).account_ref is None
