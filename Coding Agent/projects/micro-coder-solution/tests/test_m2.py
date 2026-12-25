import os

import pytest

from microcoder.tools import ToolError, edit_file, read_file


def refused(ws, path, old, new, says=""):
    before = (ws.root / path).read_bytes()
    with pytest.raises(ToolError, match=says):
        edit_file(ws, path, old, new)
    assert (ws.root / path).read_bytes() == before


def test_edit(ws):
    read_file(ws, "calc.py")
    edit_file(ws, "calc.py", "return a - b", "return a + b")
    assert "return a + b" in (ws.root / "calc.py").read_text()
    edit_file(ws, "calc.py", "return a + b", "return b + a")  # a second edit needs no second read
    assert sorted(os.listdir(ws.root)) == ["calc.py", "conftest.py", "tests"]


def test_must_be_read_first(ws):
    refused(ws, "calc.py", "a - b", "a + b", "(?i)read")


def test_changed_on_the_disk(ws):
    read_file(ws, "calc.py")
    with (ws.root / "calc.py").open("a") as file:
        file.write("# somebody else\n")
    refused(ws, "calc.py", "a - b", "a + b", "changed")


def test_not_found_and_not_unique(ws):
    read_file(ws, "calc.py")
    refused(ws, "calc.py", "a * b", "a + b", "not in")
    refused(ws, "calc.py", "return", "yield", "2 times")
    refused(ws, "calc.py", "", "x")
    refused(ws, "calc.py", "a - b", "a - b")


def test_syntax_is_checked(ws):
    read_file(ws, "calc.py")
    refused(ws, "calc.py", "return a - b", "return (a + b", "line")


def test_a_broken_file_can_be_repaired_in_steps(ws):
    (ws.root / "broken.py").write_text("def a(:\n    pass\ndef b(:\n    pass\n")
    read_file(ws, "broken.py")
    edit_file(ws, "broken.py", "def a(:", "def a():")


def test_a_crash_leaves_the_old_file(ws, monkeypatch):
    def crash(*names):
        raise OSError("the disk is gone")

    read_file(ws, "calc.py")
    before = (ws.root / "calc.py").read_bytes()
    monkeypatch.setattr(os, "replace", crash)
    with pytest.raises(OSError):
        edit_file(ws, "calc.py", "a - b", "a + b")
    assert (ws.root / "calc.py").read_bytes() == before


def test_line_endings_and_permissions_stay(ws):
    file = ws.root / "win.txt"
    file.write_bytes(b"one\r\ntwo\r\nthree\r\n")
    file.chmod(0o755)
    read_file(ws, "win.txt")
    edit_file(ws, "win.txt", "one\ntwo", "1\n2")
    assert file.read_bytes() == b"1\r\n2\r\nthree\r\n" and file.stat().st_mode & 0o777 == 0o755
