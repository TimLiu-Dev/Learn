"""LedgerFlow Python Property-Based & AI-Bug Eval Harness (stdlib unittest / pytest compatible)."""
import hmac
import hashlib
import random
import unittest


def verify_webhook_sig(secret: bytes, payload: bytes, header_sig: str) -> bool:
    expected = hmac.new(secret, payload, hashlib.sha256).hexdigest()
    return hmac.compare_digest(expected, header_sig)


def apply_transfer_atomic(balances: dict, seen: dict, key: str, src: str, dst: str, amount_cents: int):
    if not key or src == dst or not isinstance(amount_cents, int) or amount_cents <= 0:
        raise ValueError("Invalid transfer")
    if key in seen:
        prev_payload, prev_result = seen[key]
        if prev_payload != (src, dst, amount_cents):
            raise ValueError("Conflict: reused idempotency key with different payload")
        return {**prev_result, "replayed": True}
    if balances.get(src, 0) < amount_cents:
        res = {"ok": False, "replayed": False, "reason": "insufficient"}
    else:
        balances[src] = balances.get(src, 0) - amount_cents
        balances[dst] = balances.get(dst, 0) + amount_cents
        res = {"ok": True, "replayed": False, "reason": "ok"}
    seen[key] = ((src, dst, amount_cents), res)
    return dict(res)


class TestLedgerFlowInvariants(unittest.TestCase):
    def test_conservation_and_idempotency_fuzz(self):
        rng = random.Random(42)
        balances = {"a": 10000, "b": 10000, "c": 5000}
        initial_total = sum(balances.values())
        seen = {}
        keys = [f"k-{i}" for i in range(60)]
        accts = list(balances.keys())

        for _ in range(500):
            k = rng.choice(keys)
            src, dst = rng.sample(accts, 2)
            amt = rng.randint(1, 800)
            try:
                apply_transfer_atomic(balances, seen, k, src, dst, amt)
            except ValueError:
                pass
            self.assertEqual(sum(balances.values()), initial_total)
            self.assertTrue(all(v >= 0 for v in balances.values()))

    def test_webhook_hmac_verification(self):
        secret = b"whsec_test_secret"
        body = b'{"eventId":"evt_1","amountCents":500}'
        sig = hmac.new(secret, body, hashlib.sha256).hexdigest()
        self.assertTrue(verify_webhook_sig(secret, body, sig))
        self.assertFalse(verify_webhook_sig(secret, body, sig[:-1] + ("0" if sig[-1] != "0" else "1")))


if __name__ == "__main__":
    unittest.main()
