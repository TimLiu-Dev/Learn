"""Milestone 2: results that survive a crash."""
from localbench import store
from localbench.__main__ import main


def test_key_is_stable():
    assert store.key_of("mac", {"a": 1, "b": 2}) == store.key_of("mac", {"b": 2, "a": 1}), "the order in a dictionary must not matter"
    assert store.key_of("mac", 1) != store.key_of("mac", 2)
    assert len(store.key_of("mac")) == 16


def test_append_and_read(tmp_path):
    path = tmp_path / "new folder" / "results.jsonl"
    store.append(path, {"key": "a", "text": "Grüße\nzweite Zeile"})
    store.append(path, {"key": "b"})
    assert store.read(path) == [{"key": "a", "text": "Grüße\nzweite Zeile"}, {"key": "b"}]
    assert store.read(tmp_path / "nothing.jsonl") == []


def test_line_cut_by_a_crash(tmp_path):
    path = tmp_path / "results.jsonl"
    path.write_text('{"key": "a"}\n{"key": "b", "tex')
    assert store.read(path) == [{"key": "a"}]
    store.append(path, {"key": "c"})
    assert store.read(path) == [{"key": "a"}, {"key": "c"}], "the new row must not be glued to the broken line"


def test_errors_are_not_finished():
    assert store.finished([{"key": "a"}, {"key": "b", "error": "HTTP 500"}, {"kind": "session"}]) == {"a"}


def test_report_without_results(tmp_path, capsys):
    assert main(["report", str(tmp_path / "nothing.jsonl")]) == 2
    assert "no results" in capsys.readouterr().out
