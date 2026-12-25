"""The parts together, through HTTP. Passes when M1, M2, M4, M5 and M6 are done."""

import hashlib
import hmac
import json
import time

import jwt
import pytest
from cryptography.hazmat.primitives.asymmetric import rsa
from fastapi.testclient import TestClient

from services.api import app
from services.rag_mcp.answer import GroundedAnswer
from services.rag_mcp.index_docs import index_all

KEY = rsa.generate_private_key(public_exponent=65537, key_size=2048)


@pytest.fixture
def client(database_url, monkeypatch, conn, embedder, add_user, tmp_path):
    from cryptography.hazmat.primitives.serialization import Encoding, PublicFormat

    key_file = tmp_path / "public.pem"
    key_file.write_bytes(KEY.public_key().public_bytes(Encoding.PEM, PublicFormat.SubjectPublicKeyInfo))
    for name, value in {
        "DATABASE_URL": database_url,
        "AEGIS_ISSUER": "https://idp.test",
        "AEGIS_AUDIENCE": "aegisops",
        "AEGIS_JWKS_URL": "",
        "AEGIS_DEV_PUBLIC_KEY_FILE": str(key_file),
        "AEGIS_WEBHOOK_SECRET_ACME": "s3cret",
        "AEGIS_EMBEDDER": "hash",
    }.items():
        monkeypatch.setenv(name, value)
    monkeypatch.delenv("AEGIS_WEBHOOK_SECRET_GLOBEX", raising=False)
    index_all(conn, embedder)
    add_user("ana", [])
    with TestClient(app) as test_client:
        yield test_client


def login(user="ana", tenant="acme_logistics"):
    claims = {
        "iss": "https://idp.test", "aud": "aegisops", "sub": user, "tenant_id": tenant, "exp": int(time.time()) + 60,
    }  # fmt: skip
    return {"Authorization": f"Bearer {jwt.encode(claims, KEY, algorithm='RS256')}"}


def send(client, body: bytes, secret="s3cret", tenant="acme_logistics"):
    timestamp = str(int(time.time()))
    digest = hmac.new(secret.encode(), timestamp.encode() + b"." + body, hashlib.sha256).hexdigest()
    headers = {"X-Webhook-Timestamp": timestamp, "X-Webhook-Signature": f"v1={digest}"}
    return client.post(f"/v1/webhooks/{tenant}", content=body, headers=headers)


def test_health(client):
    assert client.get("/healthz").json() == {"status": "ok"}
    assert client.get("/readyz").json() == {"status": "ready"}


def test_an_order_travels_from_webhook_to_list(client):
    body = json.dumps(
        {"erp_ref": "A-1", "gross_usd": 50, "fulfillment_state": "paid", "modified_epoch_ms": 5}
    ).encode()
    assert send(client, body).json()["outcome"] == "stored"
    orders = client.get("/v1/orders", headers=login()).json()["orders"]
    assert [order["order_id"] for order in orders] == ["A-1"]


def test_webhooks_are_refused_when_anything_is_wrong(client):
    assert send(client, b"{}", secret="wrong").status_code == 401
    assert (
        send(client, b"{}", secret="", tenant="globex_health").status_code == 401
    )  # no secret set: closed, not open
    assert send(client, b"{}", tenant="unknown").status_code == 401
    assert client.post("/v1/webhooks/acme_logistics", content=b"{}").status_code == 401


def test_sign_in_is_required(client):
    assert client.get("/v1/orders").status_code == 401
    assert client.get("/v1/orders", headers={"Authorization": "Bearer nonsense"}).status_code == 401
    assert client.get("/v1/orders", headers=login(user="stranger")).status_code == 401
    assert client.post("/v1/copilot/query", json={"question": "hi"}).status_code == 401


def test_bad_cursor_is_the_callers_mistake(client):
    assert client.get("/v1/orders?cursor=nonsense", headers=login()).status_code == 400


def test_copilot_streams_events(client):
    answer = GroundedAnswer(status="answered", answer="14 days.", citations=["refund-policy#1"])

    class Llm:
        def complete(self, system, prompt):
            return answer

    app.state.make_llm = lambda tenant_id: Llm()
    response = client.post("/v1/copilot/query", json={"question": "express refund window"}, headers=login())
    assert response.headers["content-type"].startswith("text/event-stream")
    events = [json.loads(line.removeprefix("data: ")) for line in response.text.split("\n\n") if line]
    assert [event["type"] for event in events] == ["sources", "answer", "done"]


def test_a_crash_in_the_stream_reaches_the_browser_as_an_event(client):
    class Llm:
        def complete(self, system, prompt):
            raise TypeError("no API key: secret-detail")

    app.state.make_llm = lambda tenant_id: Llm()
    response = client.post("/v1/copilot/query", json={"question": "express refund window"}, headers=login())
    assert json.loads(response.text.split("data: ")[-1])["type"] == "error"
    assert "secret-detail" not in response.text
