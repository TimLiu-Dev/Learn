"""E2: let a model write a report query without letting it do harm.

The real protection is the database: the aegis_readonly role can only SELECT from orders, row-level security
shows it one tenant, and it cannot call set_config to change that. The checks here give clear errors early and
block slow or odd queries.
"""

from __future__ import annotations

from typing import Any

import psycopg
import sqlglot
from sqlglot import exp

from services.db import tenant_transaction

ALLOWED_TABLES = {"orders"}
MAX_ROWS = 100
ALLOWED_FUNCTIONS = (
    exp.Count, exp.Sum, exp.Avg, exp.Min, exp.Max, exp.Round, exp.Coalesce, exp.Lower, exp.Upper, exp.Abs,
    exp.Cast, exp.Case, exp.If, exp.And, exp.Or, exp.Exists,
)  # fmt: skip


class UnsafeSql(ValueError):
    """The message may be shown to the model so it can write a better query."""


def check_sql(sql: str) -> str:
    """Return a safe version of the query with a LIMIT of at most MAX_ROWS, or raise UnsafeSql.

    Parse with sqlglot (read="postgres"). Do not search the text for words: a parser sees through comments,
    quotes and nesting. Reject:
    - text that does not parse, or more than one statement
    - a statement that is not one SELECT, also inside WITH. Also UNION at the top, SELECT ... INTO and FOR UPDATE.
    - a table that is not in ALLOWED_TABLES, or that names a schema. Names defined by WITH are fine
      (the lab in lesson 0024 was stricter).
    - a function that is not in ALLOWED_FUNCTIONS. set_config, for example, could change the tenant.
    Keep a smaller LIMIT: tree.args.get("limit") reads it, and tree.limit(n) replaces it. Do not wrap the query.
    Return the SQL rebuilt from the parsed tree, not the original text.
    """
    # >>> your part: E2
    try:
        statements = sqlglot.parse(sql, read="postgres")
    except sqlglot.errors.SqlglotError as error:
        raise UnsafeSql("The query could not be parsed.") from error
    if len(statements) != 1 or not isinstance(statements[0], exp.Select):
        raise UnsafeSql("Write exactly one SELECT statement.")
    query = statements[0]

    forbidden = (exp.DML, exp.DDL, exp.Command, exp.Into, exp.Lock)
    for node in query.walk():
        # Select is itself a DML node in sqlglot, so allow the read-only kinds by name.
        if isinstance(node, forbidden) and not isinstance(node, exp.Query):
            raise UnsafeSql("Only reading is allowed.")
        if isinstance(node, exp.Func) and not isinstance(node, ALLOWED_FUNCTIONS):
            raise UnsafeSql(f"The function {node.sql_name().lower()} is not allowed.")

    defined_here = {cte.alias_or_name for cte in query.find_all(exp.CTE)}
    for table in query.find_all(exp.Table):
        if table.db or table.catalog or table.name not in ALLOWED_TABLES | defined_here:
            raise UnsafeSql(
                f"The table {table.sql()} is not available. Use: {', '.join(sorted(ALLOWED_TABLES))}."
            )

    limit = query.args.get("limit")
    wanted = limit.expression if isinstance(limit, exp.Limit) else None
    asked = int(wanted.this) if isinstance(wanted, exp.Literal) and wanted.this.isdigit() else MAX_ROWS
    query.set("limit", None)
    return query.limit(min(asked, MAX_ROWS)).sql(dialect="postgres")
    # <<< end


def run_report(conn: psycopg.Connection, tenant_id: str, sql: str) -> list[dict[str, Any]]:
    """Check the query, then run it in a tenant_transaction as aegis_readonly.

    Inside the transaction first run SET TRANSACTION READ ONLY and SET LOCAL statement_timeout = '3s'.
    Turn psycopg.errors.QueryCanceled and InsufficientPrivilege into UnsafeSql with a short message. Then the
    groups DataError and ProgrammingError (unknown column, SUM of a text, division by zero): use
    error.diag.message_primary, so that the model learns what to correct.
    """
    # >>> your part: E2
    safe_sql = check_sql(sql)
    try:
        with tenant_transaction(conn, tenant_id, role="aegis_readonly"):
            conn.execute("SET TRANSACTION READ ONLY")
            conn.execute("SET LOCAL statement_timeout = '3s'")
            return conn.execute(safe_sql).fetchall()
    except psycopg.errors.QueryCanceled as error:
        raise UnsafeSql("The query took too long.") from error
    except psycopg.errors.InsufficientPrivilege as error:
        raise UnsafeSql("Only the orders table is available.") from error
    except (psycopg.errors.DataError, psycopg.errors.ProgrammingError) as error:
        raise UnsafeSql(str(error.diag.message_primary)) from error
    # <<< end
