def total(lines):
    """lines: list of (name, price, quantity)"""
    result = 0
    for name, price, quantity in lines:
        result += price
    if result > 100:
        result = result * 0.9
    if result < 50:
        result += 5
    return round(result, 2)
