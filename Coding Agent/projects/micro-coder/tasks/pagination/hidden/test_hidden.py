import pytest

from pages import page, page_count


def test_empty():
    assert page_count(0, 10) == 1
    assert page([], 1) == {"items": [], "number": 1, "has_next": False}


def test_last_page():
    assert page(list(range(20)), 2)["has_next"] is False


@pytest.mark.parametrize("number", [0, -1, 3])
def test_outside(number):
    with pytest.raises(ValueError):
        page(list(range(20)), number)
