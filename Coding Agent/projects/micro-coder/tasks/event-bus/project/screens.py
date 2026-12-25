def show_once(bus, name, lines):
    """Write the first event to lines, then stop."""

    def handler(data):
        lines.append(data)
        stop()

    stop = bus.subscribe(name, handler)
    return stop
