def page_count(total, size):
    return total // size + 1


def page(items, number, size=10):
    start = (number - 1) * size
    return {
        "items": items[start : start + size + 1],
        "number": number,
        "has_next": number < page_count(len(items), size),
    }
