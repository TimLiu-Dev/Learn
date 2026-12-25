import pytest

from bus import Bus


def test_nobody_listens():
    Bus().emit("x")


def test_unsubscribed_before_its_turn():
    bus, seen = Bus(), []
    bus.subscribe("x", lambda data: stop())
    stop = bus.subscribe("x", seen.append)
    bus.emit("x", 1)
    assert seen == []


def test_added_during_emit():
    bus, seen = Bus(), []
    bus.subscribe("x", lambda data: bus.subscribe("x", seen.append) if data == 1 else None)
    bus.emit("x", 1)
    assert seen == []
    bus.emit("x", 2)
    assert seen == [2]


def test_error_does_not_stop_the_others():
    bus, seen = Bus(), []

    def broken(data):
        raise ValueError(data)

    bus.subscribe("x", broken)
    bus.subscribe("x", seen.append)
    with pytest.raises(ValueError):
        bus.emit("x", 7)
    assert seen == [7]


def test_twice():
    bus, seen = Bus(), []
    stop = bus.subscribe("x", seen.append)
    bus.subscribe("x", seen.append)
    bus.emit("x", 1)
    assert seen == [1, 1]
    stop()
    stop()
    bus.emit("x", 2)
    assert seen == [1, 1, 2]
