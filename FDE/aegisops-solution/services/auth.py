"""M4: who is calling, and for which customer."""

from __future__ import annotations

import os
from collections.abc import Callable
from dataclasses import dataclass
from pathlib import Path
from typing import Any

import jwt
import psycopg

from services.db import tenant_transaction


@dataclass(frozen=True)
class Caller:
    tenant_id: str
    user_id: str


class NotAuthenticated(Exception):
    """Send HTTP 401. The message is for logs, never for the response."""


def verify_token(token: str, find_key: Callable[[str], Any], issuer: str, audience: str) -> Caller:
    """Check a signed login token and return the caller. Raise NotAuthenticated for any problem.

    - find_key(token) returns the public key that should have signed it.
    - Use jwt.decode with an explicit algorithms list. ["RS256"] here: never read the algorithm from the token.
    - Check issuer and audience, and require exp, iss, aud and sub.
    - The customer's identity provider is configured to add a "tenant_id" claim. It must be non-empty text.
    """
    # >>> your part: M4
    try:
        claims = jwt.decode(
            token,
            find_key(token),
            algorithms=["RS256"],
            issuer=issuer,
            audience=audience,
            options={"require": ["exp", "iss", "aud", "sub"]},
        )
    except jwt.PyJWTError as error:
        raise NotAuthenticated(str(error)) from error
    tenant_id = claims.get("tenant_id")
    if not isinstance(tenant_id, str) or not tenant_id:
        raise NotAuthenticated("token has no tenant_id")
    return Caller(tenant_id=tenant_id, user_id=claims["sub"])
    # <<< end


def load_principals(conn: psycopg.Connection, caller: Caller) -> list[str]:
    """Return what this person may act as: ["group:all", "group:<name>", ..., "user:<id>"], sorted.

    Read directory_users now, on every request. A login token can stay valid for an hour after someone is
    dismissed, so the token alone is not enough. Raise NotAuthenticated when the user is unknown or inactive.
    """
    # >>> your part: M4
    with tenant_transaction(conn, caller.tenant_id):
        user = conn.execute(
            "SELECT groups FROM directory_users WHERE tenant_id = %s AND user_id = %s AND active",
            (caller.tenant_id, caller.user_id),
        ).fetchone()
    if user is None:
        raise NotAuthenticated("user is unknown or inactive")
    return sorted({"group:all", f"user:{caller.user_id}", *(f"group:{name}" for name in user["groups"])})
    # <<< end


def key_finder_from_env() -> Callable[[str], Any]:
    """Public keys from the customer's identity provider, or a local file in development. Given to you."""
    if jwks_url := os.environ.get("AEGIS_JWKS_URL"):
        client = jwt.PyJWKClient(jwks_url)
        return lambda token: client.get_signing_key_from_jwt(token).key
    key = Path(os.environ["AEGIS_DEV_PUBLIC_KEY_FILE"]).read_text()
    return lambda token: key
