from versions import is_update, newest


def test_missing_parts():
    assert not is_update("1.2", "1.2.0") and not is_update("1.2.0", "1.2")


def test_order_of_suffixes():
    order = ["2.0.0-1", "2.0.0-alpha", "2.0.0-beta", "2.0.0-beta.2", "2.0.0-beta.11", "2.0.0", "2.0.1-alpha"]
    for old, new in zip(order, order[1:]):
        assert is_update(old, new) and not is_update(new, old), (old, new)


def test_leading_v():
    assert is_update("v1.0", "1.1") and not is_update("v1.1", "1.1")
