"""LedgerFlow Python Property-Based & AI-Bug Eval Harness (stdlib unittest / pytest compatible)."""
import hmac
import hashlib
import random
import unittest


def verify_webhook_sig(secret: bytes, payload: bytes, header_sig: str) -> bool:
    expected = hmac.new(secret, payload, hashlib.sha256).hexdigest()
    return hmac.compare_digest(expected, header_sig)


def apply_transfer_atomic(
    balances: dict[tuple[str, str], int],
    seen: dict[tuple[str, str], tuple],
    tenant_id: str,
    key: str,
    src: str,
    dst: str,
    amount_cents: int,
):
    if not tenant_id or not key or src == dst or not isinstance(amount_cents, int) or amount_cents <= 0:
        raise ValueError("Invalid transfer")
    src_key = (tenant_id, src)
    dst_key = (tenant_id, dst)
    if src_key not in balances or dst_key not in balances:
        raise KeyError("Unknown or cross-tenant account blocked")

    idem_key = (tenant_id, key)
    if idem_key in seen:
        prev_payload, prev_result = seen[idem_key]
        if prev_payload != (src, dst, amount_cents):
            raise ValueError("Conflict: reused idempotency key with different payload")
        return {**prev_result, "replayed": True}

    if balances[src_key] < amount_cents:
        res = {"ok": False, "replayed": False, "reason": "insufficient"}
    else:
        balances[src_key] -= amount_cents
        balances[dst_key] += amount_cents
        res = {"ok": True, "replayed": False, "reason": "ok"}
    seen[idem_key] = ((src, dst, amount_cents), res)
    return dict(res)


class TestLedgerFlowInvariants(unittest.TestCase):
    def test_conservation_and_idempotency_fuzz(self):
        rng = random.Random(42)
        balances = {
            ("t1", "a"): 10000,
            ("t1", "b"): 10000,
            ("t1", "c"): 5000,
            ("t2", "a"): 7000,
        }
        initial_t1 = sum(v for (t, _), v in balances.items() if t == "t1")
        seen = {}
        keys = [f"k-{i}" for i in range(60)]
        accts = ["a", "b", "c"]

        for _ in range(500):
            k = rng.choice(keys)
            src, dst = rng.sample(accts, 2)
            amt = rng.randint(1, 800)
            try:
                apply_transfer_atomic(balances, seen, "t1", k, src, dst, amt)
            except ValueError:
                pass
            self.assertEqual(sum(v for (t, _), v in balances.items() if t == "t1"), initial_t1)
            self.assertEqual(balances[("t2", "a")], 7000)
            self.assertTrue(all(v >= 0 for v in balances.values()))

    def test_cross_tenant_idor_blocked(self):
        balances = {("t1", "vault"): 9000, ("t2", "attacker"): 100}
        seen = {}
        with self.assertRaises(KeyError):
            apply_transfer_atomic(balances, seen, "t2", "k1", "vault", "attacker", 500)
        self.assertEqual(balances[("t1", "vault")], 9000)

    def test_webhook_hmac_verification(self):
        secret = b"whsec_test_secret"
        body = b'{"eventId":"evt_1","amountCents":500}'
        sig = hmac.new(secret, body, hashlib.sha256).hexdigest()
        self.assertTrue(verify_webhook_sig(secret, body, sig))
        self.assertFalse(verify_webhook_sig(secret, body, sig[:-1] + ("0" if sig[-1] != "0" else "1")))


if __name__ == "__main__":
    unittest.main()
