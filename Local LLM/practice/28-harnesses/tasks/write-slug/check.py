import sys

sys.path.insert(0, sys.argv[1])
from slug import slug

for args, expected in [
    (("Hello, World!",), "hello-world"), (("  Crème  brûlée -- easy ",), "creme-brulee-easy"), (("Straße 7",), "strasse-7"),
    (("one two three", 8), "one-two"), (("one two three", 7), "one-two"), (("one two three", 6), "one"),
    (("extraordinary day", 5), "extra"), (("???",), "untitled"), (("日本",), "untitled"),
]:
    got = slug(*args)
    assert got == expected, f"slug{args} is {got!r}, expected {expected!r}"
