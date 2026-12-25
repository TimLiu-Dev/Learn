def page_count(total, size):
    return max(1, (total + size - 1) // size)


def page(items, number, size=10):
    pages = page_count(len(items), size)
    if not 1 <= number <= pages:
        raise ValueError(f"page must be between 1 and {pages}")
    start = (number - 1) * size
    return {"items": items[start : start + size], "number": number, "has_next": number < pages}
