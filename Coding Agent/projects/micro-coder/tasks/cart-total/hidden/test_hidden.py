from shop.cart import total


def test_empty_without_coupon():
    assert total([]) == 0


def test_half_cent_is_rounded_up():
    assert total([{"price": 5, "quantity": 1}], coupon=50) == 3 + 490
    assert total([{"price": 105, "quantity": 1}], coupon=10) == 95 + 490


def test_free_shipping_after_discount():
    assert total([{"price": 5000, "quantity": 1}], coupon=10) == 4500 + 490
    assert total([{"price": 6000, "quantity": 1}], coupon=10) == 5400
    assert total([{"price": 5000, "quantity": 1}]) == 5000
