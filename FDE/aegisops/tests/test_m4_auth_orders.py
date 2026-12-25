import base64
import json
import time

import jwt
import pytest
from cryptography.hazmat.primitives.asymmetric import rsa

from services.auth import Caller, NotAuthenticated, load_principals, verify_token
from services.orders import BadCursor, decode_cursor, encode_cursor, list_orders

KEY = rsa.generate_private_key(public_exponent=65537, key_size=2048)
OTHER_KEY = rsa.generate_private_key(public_exponent=65537, key_size=2048)
ISSUER, AUDIENCE = "https://idp.test", "aegisops"


def token(key=KEY, algorithm="RS256", **changes) -> str:
    claims = {
        "iss": ISSUER, "aud": AUDIENCE, "sub": "ana", "exp": int(time.time()) + 600, "tenant_id": "acme_logistics",
    } | changes  # fmt: skip
    return jwt.encode({k: v for k, v in claims.items() if v is not None}, key, algorithm=algorithm)


def check(value: str) -> Caller:
    return verify_token(value, lambda _: KEY.public_key(), ISSUER, AUDIENCE)


def test_valid_token():
    assert check(token()) == Caller("acme_logistics", "ana")


@pytest.mark.parametrize(
    "changes",
    [
        {"iss": "https://evil.test"},
        {"aud": "another-app"},
        {"exp": 1},
        {"exp": None},
        {"sub": None},
        {"tenant_id": None},
        {"tenant_id": ""},
        {"tenant_id": 7},
        {"key": OTHER_KEY},
        {"key": None, "algorithm": "none"},
        {"key": "x" * 64, "algorithm": "HS256"},
        {"algorithm": "RS512"},  # the right key, but not the algorithm that we agreed on
    ],
)
def test_bad_tokens_are_refused(changes):
    with pytest.raises(NotAuthenticated):
        check(token(**changes))


def test_garbage_is_refused():
    with pytest.raises(NotAuthenticated):
        check("not.a.token")


def test_principals_come_from_the_directory(conn, add_user):
    add_user("ana", ["finance", "ops"])
    assert load_principals(conn, Caller("acme_logistics", "ana")) == [
        "group:all", "group:finance", "group:ops", "user:ana",
    ]  # fmt: skip


def test_switched_off_unknown_and_other_tenants_users_are_refused(conn, add_user):
    add_user("bo", ["finance"], active=False)
    add_user("ana", ["finance"], tenant="globex_health")
    for user in ("bo", "nobody", "ana"):
        with pytest.raises(NotAuthenticated):
            load_principals(conn, Caller("acme_logistics", user))


def test_pages_have_no_gaps_or_repeats_even_with_equal_times(conn, add_order):
    for n in range(7):
        add_order(f"O-{n}", updated=1000 if n < 5 else 2000)
    seen, cursor = [], None
    while True:
        page = list_orders(conn, "acme_logistics", cursor, limit=2)
        seen += [order["order_id"] for order in page["orders"]]
        cursor = page["next_cursor"]
        if cursor is None:
            break
    assert seen == ["O-6", "O-5", "O-4", "O-3", "O-2", "O-1", "O-0"]


def test_new_orders_do_not_shift_the_next_page(conn, add_order):
    for n in range(4):
        add_order(f"O-{n}", updated=1000 + n)
    first = list_orders(conn, "acme_logistics", limit=2)
    add_order("NEW", updated=5000)
    second = list_orders(conn, "acme_logistics", first["next_cursor"], limit=2)
    assert [order["order_id"] for order in second["orders"]] == ["O-1", "O-0"]
    assert second["next_cursor"] is None


def test_other_tenants_orders_are_never_listed(conn, add_order):
    add_order("THEIRS", tenant="globex_health")
    assert list_orders(conn, "acme_logistics") == {"orders": [], "next_cursor": None}


@pytest.mark.parametrize("limit", [0, -1, 100_000])
def test_strange_limits_are_corrected(conn, add_order, limit):
    add_order("O-1")
    assert len(list_orders(conn, "acme_logistics", limit=limit)["orders"]) == 1


def test_cursor_round_trip():
    assert decode_cursor(encode_cursor(1000, "Bestellung-é")) == (1000, "Bestellung-é")


@pytest.mark.parametrize(
    "value",
    ["x", "é", 7, [1], ["1", "a"], [1, 2], [1, "a", 3], [True, "a"], [10**20, "a"], [1, "\x00"], None],
)
def test_bad_cursors_are_refused(value):
    cursor = (
        value if isinstance(value, str) else base64.urlsafe_b64encode(json.dumps(value).encode()).decode()
    )
    with pytest.raises(BadCursor):
        decode_cursor(cursor)


def test_a_page_has_at_most_100_orders(conn, add_order):
    for n in range(101):
        add_order(f"O-{n}")
    assert len(list_orders(conn, "acme_logistics", limit=100_000)["orders"]) == 100
