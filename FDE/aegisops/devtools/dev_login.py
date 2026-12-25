"""Play the customer's identity provider on your own computer. Never use this in production. Given to you.

uv run python -m devtools.dev_login setup                      once: make a key pair in .dev-keys/
uv run --env-file .env python -m devtools.dev_login seed       add demo people, documents
uv run --env-file .env python -m devtools.dev_login token acme_logistics ana
"""

from __future__ import annotations

import os
import sys
import time
from pathlib import Path

import jwt
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import rsa

from services.db import connect, migrate, tenant_transaction
from services.rag_mcp.embeddings import embedder_from_env
from services.rag_mcp.index_docs import index_all

KEYS = Path(".dev-keys")
PEOPLE = [
    ("acme_logistics", "ana", ["support"]),
    ("acme_logistics", "bo", ["finance", "refund-approvers"]),
    ("globex_health", "chi", ["support"]),
]


def setup() -> None:
    if (KEYS / "private.pem").exists():
        sys.exit(".dev-keys already exists")
    KEYS.mkdir(mode=0o700, exist_ok=True)
    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    pem, plain = serialization.Encoding.PEM, serialization.NoEncryption()
    (KEYS / "private.pem").write_bytes(key.private_bytes(pem, serialization.PrivateFormat.PKCS8, plain))
    (KEYS / "public.pem").write_bytes(
        key.public_key().public_bytes(pem, serialization.PublicFormat.SubjectPublicKeyInfo)
    )


def seed() -> None:
    with connect(os.environ["DATABASE_URL"]) as conn:
        migrate(conn)
        for tenant_id, user_id, groups in PEOPLE:
            with tenant_transaction(conn, tenant_id):
                conn.execute(
                    "INSERT INTO directory_users VALUES (%s, %s, true, %s) ON CONFLICT DO NOTHING",
                    (tenant_id, user_id, groups),
                )
        try:
            index_all(conn, embedder_from_env())
        except NotImplementedError:
            print("The people are saved. The documents need milestone M5: run seed again after it.")


def make_token(tenant_id: str, user_id: str) -> str:
    claims = {
        "iss": os.environ["AEGIS_ISSUER"],
        "aud": os.environ["AEGIS_AUDIENCE"],
        "sub": user_id,
        "tenant_id": tenant_id,
        "exp": int(time.time()) + 8 * 3600,
    }
    return jwt.encode(claims, (KEYS / "private.pem").read_bytes(), algorithm="RS256")


if __name__ == "__main__":
    match sys.argv[1:]:
        case ["setup"]:
            setup()
        case ["seed"]:
            seed()
        case ["token", tenant, user]:
            print(make_token(tenant, user))
        case _:
            sys.exit(__doc__)
