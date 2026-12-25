def overlaps(a, b):
    return a[0] < b[1] and b[0] < a[1]


def free_rooms(rooms, bookings, wish):
    """rooms: names. bookings: list of (room, arrival, departure)."""
    busy = {room for room, arrival, departure in bookings if overlaps((arrival, departure), wish)}
    return sorted(room for room in rooms if room not in busy)
