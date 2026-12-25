from slugs import slugify


def test_accents():
    assert slugify("Café Zürich") == "cafe-zurich"


def test_nothing_left():
    assert slugify("???") == slugify("") == "untitled"


def test_edges():
    assert slugify("--A_b 2--") == "a-b-2"
