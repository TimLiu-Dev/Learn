from shop.money import percent_off

SHIPPING = 490
FREE_FROM = 5000


def total(items, coupon=0):
    """Items look like {"price": 199, "quantity": 2}."""
    if not items:
        return 0
    goods = percent_off(sum(i["price"] * i["quantity"] for i in items), coupon)
    return goods if goods >= FREE_FROM else goods + SHIPPING
