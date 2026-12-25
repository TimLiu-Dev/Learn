def overlaps(a, b):
    return a[0] < b[0] < a[1] or a[0] < b[1] < a[1]


def free_rooms(rooms, bookings, wish):
    """rooms: names. bookings: list of (room, arrival, departure)."""
    busy = {room for room, arrival, departure in bookings if arrival <= wish[0] <= departure}
    return [room for room in rooms if room not in busy]
