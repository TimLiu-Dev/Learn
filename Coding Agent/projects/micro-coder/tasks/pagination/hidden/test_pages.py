from pages import page, page_count


def test_count():
    assert page_count(20, 10) == 2
    assert page_count(21, 10) == 3


def test_no_item_twice():
    items = list(range(25))
    assert page(items, 1)["items"] + page(items, 2)["items"] + page(items, 3)["items"] == items
