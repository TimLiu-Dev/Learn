"""Milestone 8: a limit for a public address. Everybody can use it, and you pay for the model."""

from datetime import date

import psycopg

SCHEMA = "CREATE TABLE IF NOT EXISTS usage (day date PRIMARY KEY, questions int NOT NULL)"


def take(db: psycopg.Connection, limit: int, day: date | None = None) -> bool:
    """Count one question for this day (default: date.today()). True if it is allowed, False if the limit was already reached.

    The number is in the database and not in a variable: a cloud platform stops your server when nobody uses it,
    and it can start several at the same time. Each would begin at 0.

    Do not read the number first and write it afterwards. Two servers could both read 99 and both allow number 100.
    One statement does both, and PostgreSQL lets only one server at a time change the row:

        INSERT INTO usage VALUES (<day>, 1)
        ON CONFLICT (day) DO UPDATE SET questions = usage.questions + 1 WHERE usage.questions < <limit>
        RETURNING questions

    It returns a row when it counted, and no row when the limit was reached. A limit of 0 or less allows nothing:
    check this first, because the first question of a day would not reach the WHERE.
    """
    # >>> your part: take
    if limit <= 0:
        return False
    row = db.execute(
        "INSERT INTO usage VALUES (%s, 1) ON CONFLICT (day) DO UPDATE SET questions = usage.questions + 1 WHERE usage.questions < %s RETURNING questions",
        (day or date.today(), limit),
    ).fetchone()
    return row is not None
    # <<< end
