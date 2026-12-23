"""Run from the project folder: python3 -m unittest discover -s tests -v   (no AWS account needed)"""

import json
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "src"))

import proofs

GOOD = {"orderId": "o1", "contentType": "image/jpeg", "sizeBytes": 1000}


def s3_message(message_id, *keys):
    records = [{"s3": {"object": {"key": key}}} for key in keys]
    return {"messageId": message_id, "body": json.dumps({"Records": records})}


class ValidateRequest(unittest.TestCase):
    def test_returns_only_known_fields(self):
        self.assertEqual(proofs.validate_request({**GOOD, "owner": "attacker"}), GOOD)

    def test_accepts_the_exact_size_limit(self):
        body = {**GOOD, "sizeBytes": proofs.MAX_BYTES}
        self.assertEqual(proofs.validate_request(body), body)

    def test_rejects_bad_values(self):
        bad = [
            {"orderId": ""}, {"orderId": 7}, {"contentType": "image/gif"}, {"sizeBytes": 0},
            {"sizeBytes": proofs.MAX_BYTES + 1}, {"sizeBytes": "1000"}, {"sizeBytes": True},
        ]
        for change in bad:
            with self.subTest(change), self.assertRaises(ValueError):
                proofs.validate_request({**GOOD, **change})

    def test_rejects_missing_fields_and_non_objects(self):
        for body in ({}, [], None, "text"):
            with self.subTest(body), self.assertRaises(ValueError):
                proofs.validate_request(body)


class DetectType(unittest.TestCase):
    def test_detects_from_bytes(self):
        self.assertEqual(proofs.detect_type(b"\xff\xd8\xff\xe0rest"), "image/jpeg")
        self.assertEqual(proofs.detect_type(b"\x89PNG\r\n\x1a\nrest"), "image/png")

    def test_unknown_or_short_input(self):
        for data in (b"", b"\xff\xd8", b"\x89PNG", b"<html>"):
            with self.subTest(data):
                self.assertIsNone(proofs.detect_type(data))


class KeysFromMessage(unittest.TestCase):
    def test_decodes_keys(self):
        body = s3_message("m", "uploads/a+b/p%2B1")["body"]
        self.assertEqual(proofs.keys_from_message(body), ["uploads/a b/p+1"])

    def test_ignores_the_s3_test_event(self):
        self.assertEqual(proofs.keys_from_message('{"Service":"Amazon S3","Event":"s3:TestEvent"}'), [])


class ProcessBatch(unittest.TestCase):
    def test_reports_only_the_failed_messages(self):
        seen = []

        def handle(key):
            seen.append(key)
            if key == "bad":
                raise RuntimeError("boom")

        event = {"Records": [
            s3_message("m1", "a"), s3_message("m2", "bad"), {"messageId": "m3", "body": "not json"}, s3_message("m4", "b"),
        ]}
        result = proofs.process_batch(event, handle)
        self.assertEqual(result, {"batchItemFailures": [{"itemIdentifier": "m2"}, {"itemIdentifier": "m3"}]})
        self.assertEqual(seen, ["a", "bad", "b"])


class ViewFor(unittest.TestCase):
    ITEM = {"proofId": "p1", "orderId": "o1", "status": "READY", "owner": "u1", "objectKey": "uploads/u1/p1"}

    def test_owner_sees_public_fields_only(self):
        self.assertEqual(proofs.view_for(self.ITEM, "u1"), {"proofId": "p1", "orderId": "o1", "status": "READY"})

    def test_stranger_and_missing_look_identical(self):
        self.assertIsNone(proofs.view_for(self.ITEM, "u2"))
        self.assertIsNone(proofs.view_for(None, "u2"))


if __name__ == "__main__":
    unittest.main()
