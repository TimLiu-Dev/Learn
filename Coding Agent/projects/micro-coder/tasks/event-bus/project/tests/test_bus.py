from bus import Bus
from screens import show_once


def test_handler_that_stops_itself():
    bus, first, second = Bus(), [], []
    show_once(bus, "price", first)
    bus.subscribe("price", second.append)
    bus.emit("price", 1)
    bus.emit("price", 2)
    assert first == [1] and second == [1, 2]
