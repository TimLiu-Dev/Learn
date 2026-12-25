from datetime import date

from bookings import free_rooms, overlaps


def d(day):
    return date(2027, 5, day)


def test_same_dates_overlap():
    assert overlaps((d(1), d(5)), (d(1), d(5)))


def test_arrival_on_departure_day():
    assert not overlaps((d(1), d(5)), (d(5), d(8)))
    assert free_rooms(["A"], [("A", d(1), d(5))], (d(5), d(8))) == ["A"]
