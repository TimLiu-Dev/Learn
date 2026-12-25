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
    # TODO E3
    raise NotImplementedError("E3")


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
    # TODO E3
    raise NotImplementedError("E3")
