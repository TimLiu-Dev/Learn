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
    # TODO M4
    raise NotImplementedError("M4")


def load_principals(conn: psycopg.Connection, caller: Caller) -> list[str]:
    """Return what this person may act as: ["group:all", "group:<name>", ..., "user:<id>"], sorted.

    Read directory_users now, on every request. A login token can stay valid for an hour after someone is
    dismissed, so the token alone is not enough. Raise NotAuthenticated when the user is unknown or inactive.
    """
    # TODO M4
    raise NotImplementedError("M4")


def key_finder_from_env() -> Callable[[str], Any]:
    """Public keys from the customer's identity provider, or a local file in development. Given to you."""
    if jwks_url := os.environ.get("AEGIS_JWKS_URL"):
        client = jwt.PyJWKClient(jwks_url)
        return lambda token: client.get_signing_key_from_jwt(token).key
    key = Path(os.environ["AEGIS_DEV_PUBLIC_KEY_FILE"]).read_text()
    return lambda token: key
