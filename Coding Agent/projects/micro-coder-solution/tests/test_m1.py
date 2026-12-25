import pytest

from microcoder.tools import ToolError, list_files, read_file, search


@pytest.mark.parametrize("path", ["../work-evil/secret.txt", "/etc/hosts", "tests/../../work-evil/secret.txt", "link/secret.txt"])
def test_nothing_outside_the_workspace(ws, path):
    (ws.root / "link").symlink_to(ws.root.parent / "work-evil")
    with pytest.raises(ToolError):
        read_file(ws, path)


def test_read_with_line_numbers(ws):
    assert read_file(ws, "calc.py", 1, 2) == "1: def add(a, b):\n2:     return a - b\n... 4 more lines. Continue with start=3."
    assert read_file(ws, "calc.py", 5) == "5: def double(a):\n6:     return add(a, a)"
    assert ws.seen["calc.py"].startswith("def add")


def test_read_mistakes_are_explained(ws):
    (ws.root / "image.png").write_bytes(b"\x89PNG\xff\xfe")
    (ws.root / "empty.py").write_text("")
    for path, start in (("nothing.py", 1), ("tests", 1), ("image.png", 1), ("calc.py", 99)):
        with pytest.raises(ToolError):
            read_file(ws, path, start)
    assert read_file(ws, "empty.py") == "(empty file)"


def test_search(ws):
    (ws.root / "image.png").write_bytes(b"def \xff\xfe")
    assert search(ws, r"def \w+\(") == "calc.py:1: def add(a, b):\ncalc.py:5: def double(a):\ntests/test_calc.py:4: def test_add():"
    assert search(ws, "nothing like this") == "No matches."
    with pytest.raises(ToolError):
        search(ws, "(")


def test_line_endings_are_remembered(ws):
    (ws.root / "win.txt").write_bytes(b"one\r\ntwo\r\n")
    assert read_file(ws, "win.txt") == "1: one\n2: two" and ws.seen["win.txt"] == "one\r\ntwo\r\n"


def test_numbers_below_one_count_as_one(ws):
    assert read_file(ws, "calc.py", -3, 0) == read_file(ws, "calc.py", 1, 1)


def test_search_shows_no_secrets_and_nothing_outside(ws):
    (ws.root / ".env").write_text("KEY=secret")
    (ws.root / "link.txt").symlink_to(ws.root.parent / "work-evil" / "secret.txt")
    assert search(ws, "secret") == "No matches."


def test_search_has_a_limit(ws):
    (ws.root / "big.txt").write_text("needle " + "x" * 5000 + "\n" + "needle\n" * 100)
    result = search(ws, "needle", limit=3).splitlines()
    assert len(result) == 4 and result[-1].startswith("... more matches") and len(result[0]) < 230


def test_exactly_the_limit_has_no_more(ws):
    (ws.root / "three.txt").write_text("needle\n" * 3)
    assert "more matches" not in search(ws, "needle", limit=3)


def test_list_skips_generated_folders(ws):
    (ws.root / "__pycache__").mkdir()
    (ws.root / "__pycache__" / "x.pyc").write_text("")
    assert list_files(ws) == "calc.py\nconftest.py\ntests/test_calc.py"
