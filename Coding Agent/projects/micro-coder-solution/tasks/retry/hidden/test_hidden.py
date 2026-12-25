import pytest

from retrying import TemporaryError, retry


def run(errors, **options):
    waits, errors = [], list(errors)

    def call():
        if errors:
            raise errors.pop(0)
        return "ok"

    try:
        return retry(call, sleep=waits.append, **options), waits
    except TemporaryError as error:
        return str(error), waits


def test_doubles_up_to_the_limit():
    assert run([TemporaryError()] * 4, base=2, max_delay=10) == ("ok", [2, 4, 8, 10])


def test_no_wait_after_the_last():
    assert run([TemporaryError("a"), TemporaryError("b"), TemporaryError("c")], attempts=3) == ("c", [1, 2])


def test_retry_after():
    assert run([TemporaryError(retry_after=60), TemporaryError(retry_after=0)]) == ("ok", [60, 0])
