"""Milestone 1: the sandbox for files."""
import pytest
from agent_team.files import Files, Refused, digest


@pytest.fixture
def files(config):
    return Files(config.docs, config.output)


def test_names(files):
    assert files.names() == ["a.md", "b.md", "c.md", "sub/d.md"], "no hidden files, no links that lead outside"


@pytest.mark.parametrize("name", ["../secret.txt", "/etc/hosts", ".env", "link.md", "sub", "sub/../../secret.txt", "ghost.md"])
def test_read_refuses(files, name):
    with pytest.raises(Refused):
        files.read(name)


def test_read(files):
    assert "1990" in files.read("a.md") and "Delta" in files.read("sub/d.md")


def test_search(files):
    lines = files.search("login timeout, tea").splitlines()
    assert lines == ["sub/d.md:1: Delta login timeout is 30.", "a.md:2: It likes tea."], "the line with two of the words comes first"
    assert "Nothing" in files.search("zebra")


def test_search_is_short(files):
    (files.docs / "long.md").write_text("tea\n" * 500)
    lines = files.search("tea").splitlines()
    assert len(lines) == 41 and "501" in lines[-1], "40 lines, and one that says how many were found"


def test_free_places(files, folder):
    assert files.is_free(folder / "output" / "x" / "r.md")
    assert not files.is_free(folder / "r.md")
    assert not files.is_free(folder / "output" / ".." / "r.md")
    assert not files.is_free(folder / "output-2" / "r.md"), "the name only begins in the same way"


def test_link_inside_output(files, folder):
    (folder / "output").mkdir()
    (folder / "output" / "exit").symlink_to(folder)
    assert not files.is_free(folder / "output" / "exit" / "r.md")


def test_save(files, folder):
    for _ in range(2):
        files.save(folder / "output" / "r.md", "hello")
    assert [p.name for p in (folder / "output").iterdir()] == ["r.md"], "no temporary file stays behind"


def test_save_outside_needs_the_same_text(files, folder):
    target = folder / "r.md"
    for approved in ("", digest(target, "another text"), digest(folder / "x.md", "hello")):
        with pytest.raises(Refused):
            files.save(target, "hello", approved)
    assert not target.exists()
    files.save(target, "hello", digest(target, "hello"))
    assert target.read_text() == "hello"


def test_no_tool_can_write(files):
    assert set(files.tools()) == {"list_files", "search_text", "read_file"}
