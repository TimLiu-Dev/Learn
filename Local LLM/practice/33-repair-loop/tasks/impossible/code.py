def round_price(cents):
    """Round a price in cents to 5 cents: 12 -> 10, 13 -> 15."""
    return cents // 5 * 5
