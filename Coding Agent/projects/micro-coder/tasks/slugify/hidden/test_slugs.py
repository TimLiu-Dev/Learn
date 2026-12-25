from slugs import slugify


def test_simple():
    assert slugify("Hello World") == "hello-world"


def test_groups():
    assert slugify("Hello,  World!") == "hello-world"
