import pytest

from retrying import TemporaryError, retry


def test_other_errors_are_not_repeated():
    calls = []

    def call():
        calls.append(1)
        raise ValueError("wrong card")

    with pytest.raises(ValueError):
        retry(call, sleep=lambda s: None)
    assert len(calls) == 1
