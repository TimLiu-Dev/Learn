from datetime import date
from itertools import combinations

from bookings import free_rooms, overlaps


def d(day):
    return date(2027, 5, day)


def test_every_combination():
    stays = [(d(a), d(b)) for a, b in combinations(range(1, 7), 2)]
    for a in stays:
        for b in stays:
            nights = {x for x in range(a[0].day, a[1].day)} & {x for x in range(b[0].day, b[1].day)}
            assert overlaps(a, b) == bool(nights), (a, b)
            assert free_rooms(["A"], [("A", *a)], b) == ([] if nights else ["A"])


def test_order():
    assert free_rooms(["C", "A", "B"], [("B", d(1), d(9))], (d(2), d(3))) == ["A", "C"]
