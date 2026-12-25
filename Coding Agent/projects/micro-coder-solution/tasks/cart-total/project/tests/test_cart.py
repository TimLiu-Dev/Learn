from shop.cart import total


def test_without_coupon():
    assert total([{"price": 1000, "quantity": 2}]) == 2490


def test_discount_is_for_the_whole_cart():
    assert total([{"price": 199, "quantity": 3}], coupon=10) == 537 + 490


def test_empty_cart_costs_nothing():
    assert total([], coupon=10) == 0
