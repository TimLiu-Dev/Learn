"""E3: a person approves one exact action, and it happens exactly once."""

from __future__ import annotations

from decimal import Decimal, InvalidOperation
from typing import Any

import psycopg
from psycopg.types.json import Jsonb

from services.auth import Caller
from services.db import tenant_transaction

APPROVER_GROUP = "group:refund-approvers"


class ApprovalError(Exception):
    """code is one of INVALID_REFUND, NOT_ALLOWED, NOT_PENDING."""

    def __init__(self, code: str) -> None:
        super().__init__(code)
        self.code = code


def request_refund(conn: psycopg.Connection, caller: Caller, order_id: str, amount_usd: str) -> str:
    """Store a pending approval with the exact arguments and return its id. Pay nothing.

    The order must exist for this tenant, and the amount must be more than 0, at most 2 decimals and at most the
    order's amount. Otherwise raise ApprovalError("INVALID_REFUND").
    """
    # >>> your part: E3
    try:
        amount = Decimal(amount_usd)
        valid = amount.is_finite() and amount > 0 and amount == amount.quantize(Decimal("0.01"))
    except InvalidOperation:
        valid = False
    if not valid:
        raise ApprovalError("INVALID_REFUND")
    with tenant_transaction(conn, caller.tenant_id):
        order = conn.execute(
            "SELECT amount_usd FROM orders WHERE tenant_id = %s AND order_id = %s",
            (caller.tenant_id, order_id),
        ).fetchone()
        if order is None or amount > order["amount_usd"]:
            raise ApprovalError("INVALID_REFUND")
        row = conn.execute(
            """
            INSERT INTO approvals (tenant_id, tool_name, arguments, requested_by)
            VALUES (%s, 'refund', %s, %s) RETURNING id
            """,
            (caller.tenant_id, Jsonb({"order_id": order_id, "amount_usd": str(amount)}), caller.user_id),
        ).fetchone()
    return str(row["id"])
    # <<< end


def list_pending(conn: psycopg.Connection, caller: Caller) -> list[dict[str, Any]]:
    """Given to you."""
    with tenant_transaction(conn, caller.tenant_id):
        return conn.execute(
            """
            SELECT id::text, tool_name, arguments, requested_by FROM approvals
            WHERE tenant_id = %s AND status = 'pending' ORDER BY created_at
            """,
            (caller.tenant_id,),
        ).fetchall()


def decide(
    conn: psycopg.Connection, caller: Caller, principals: list[str], approval_id: str, approve: bool
) -> str:
    """Approve and pay, or reject. Return the new status: "executed" or "rejected".

    - Only members of APPROVER_GROUP decide, and never on their own request, also not to reject it: ApprovalError("NOT_ALLOWED").
    - Two people may click at the same moment. Change the status with one UPDATE ... WHERE status = 'pending'
      ... RETURNING. No row back: ApprovalError("NOT_PENDING"), also for an unknown id or another tenant.
    - Insert the refund in the SAME transaction, from the stored arguments, never from new input.
    - All refunds of one order together may not exceed its amount: ApprovalError("INVALID_REFUND"), and the
      approval stays pending. Lock the order first (SELECT ... FOR UPDATE), because two approvals for
      the same order can be decided at the same moment.
    """
    # >>> your part: E3
    if APPROVER_GROUP not in principals:
        raise ApprovalError("NOT_ALLOWED")
    status = "executed" if approve else "rejected"
    with tenant_transaction(conn, caller.tenant_id):
        approval = conn.execute(
            """
            UPDATE approvals SET status = %s, decided_by = %s, decided_at = now()
            WHERE tenant_id = %s AND id::text = %s AND status = 'pending'
            RETURNING id, arguments, requested_by
            """,
            (status, caller.user_id, caller.tenant_id, approval_id),
        ).fetchone()
        if approval is None:
            raise ApprovalError("NOT_PENDING")
        if approval["requested_by"] == caller.user_id:
            raise ApprovalError("NOT_ALLOWED")  # leaving the block with an error undoes the UPDATE
        if approve:
            arguments = approval["arguments"]
            target = (caller.tenant_id, arguments["order_id"])
            order = conn.execute(
                "SELECT amount_usd FROM orders WHERE tenant_id = %s AND order_id = %s FOR UPDATE", target
            ).fetchone()
            paid = conn.execute(
                "SELECT coalesce(sum(amount_usd), 0) AS usd FROM refunds WHERE tenant_id = %s AND order_id = %s",
                target,
            ).fetchone()
            if order is None or paid["usd"] + Decimal(arguments["amount_usd"]) > order["amount_usd"]:
                raise ApprovalError("INVALID_REFUND")
            conn.execute(
                "INSERT INTO refunds (tenant_id, approval_id, order_id, amount_usd) VALUES (%s, %s, %s, %s)",
                (caller.tenant_id, approval["id"], arguments["order_id"], arguments["amount_usd"]),
            )
    return status
    # <<< end
