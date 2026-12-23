"""Run with: python3 -m unittest discover -s lambda   (needs no AWS account and no packages)"""

import json
import unittest
from types import SimpleNamespace

from order_worker import process


class ConditionalCheckFailedException(Exception):
    pass


class FakeTable:
    """Stands in for a DynamoDB table: the same put_item contract, held in a dict."""

    def __init__(self):
        self.items = {}
        exceptions = SimpleNamespace(ConditionalCheckFailedException=ConditionalCheckFailedException)
        self.meta = SimpleNamespace(client=SimpleNamespace(exceptions=exceptions))

    def put_item(self, Item, ConditionExpression):
        if Item["orderId"] in self.items:
            raise ConditionalCheckFailedException()
        self.items[Item["orderId"]] = Item


def sqs_event(*bodies):
    return {"Records": [{"messageId": f"m{i}", "body": body} for i, body in enumerate(bodies)]}


class ProcessTest(unittest.TestCase):
    def setUp(self):
        self.table = FakeTable()

    def test_stores_a_valid_order(self):
        result = process(sqs_event(json.dumps({"orderId": "o1", "qty": 2})), self.table)
        self.assertEqual(result, {"batchItemFailures": []})
        self.assertEqual(self.table.items["o1"]["qty"], 2)

    def test_redelivery_is_success_and_stores_once(self):
        body = json.dumps({"orderId": "o1", "qty": 2})
        result = process(sqs_event(body, body), self.table)
        self.assertEqual(result, {"batchItemFailures": []})
        self.assertEqual(len(self.table.items), 1)

    def test_only_the_poison_message_is_reported(self):
        good = json.dumps({"orderId": "o1", "qty": 1})
        for poison in ("not json", "[]", json.dumps({"orderId": "o2", "qty": 0}), json.dumps({"qty": 1})):
            with self.subTest(poison=poison):
                result = process(sqs_event(good, poison), FakeTable())
                self.assertEqual(result, {"batchItemFailures": [{"itemIdentifier": "m1"}]})


if __name__ == "__main__":
    unittest.main()
