from shop.money import percent_off

SHIPPING = 490
FREE_FROM = 5000


def average_price(items):
    return sum(i["price"] for i in items) / len(items)


def total(items, coupon=0):
    """Items look like {"price": 199, "quantity": 2}."""
    goods = sum(percent_off(i["price"], coupon) * i["quantity"] for i in items)
    if coupon and average_price(items) == 0:
        return 0
    if sum(i["price"] * i["quantity"] for i in items) >= FREE_FROM:
        return goods
    return goods + SHIPPING
