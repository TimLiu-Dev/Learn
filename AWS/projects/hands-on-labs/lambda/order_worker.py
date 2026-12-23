"""Consumes order messages from SQS and stores each order once in DynamoDB."""

import json
import os


def parse_order(body: str) -> dict:
    """Validate one message body. Raises ValueError for anything malformed."""
    order = json.loads(body)
    order_id = order.get("orderId") if isinstance(order, dict) else None
    if not isinstance(order_id, str) or not order_id:
        raise ValueError("orderId is required")
    qty = order.get("qty")
    if type(qty) is not int or qty <= 0:
        raise ValueError("qty must be a positive integer")
    return {"orderId": order_id, "qty": qty}


def save_once(table, order: dict) -> bool:
    """Store the order. Returns False when a redelivered message was already stored."""
    try:
        table.put_item(Item=order, ConditionExpression="attribute_not_exists(orderId)")
        return True
    except table.meta.client.exceptions.ConditionalCheckFailedException:
        return False


def process(event: dict, table) -> dict:
    """Return the partial batch response, so SQS retries only the failed messages."""
    failures = []
    for record in event["Records"]:
        message_id = record["messageId"]
        try:
            order = parse_order(record["body"])
            stored = save_once(table, order)
            print(json.dumps({"level": "info", "msg": "stored" if stored else "duplicate", "orderId": order["orderId"]}))
        except Exception as err:  # One bad message must not fail the whole batch
            print(json.dumps({"level": "error", "msg": "failed", "messageId": message_id, "error": str(err)}))
            failures.append({"itemIdentifier": message_id})
    return {"batchItemFailures": failures}


_table = None


def handler(event, context):
    global _table
    if _table is None:  # Created once per execution environment, then reused by warm invocations
        import boto3

        _table = boto3.resource("dynamodb").Table(os.environ["TABLE_NAME"])
    return process(event, _table)
