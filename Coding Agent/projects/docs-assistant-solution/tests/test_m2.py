import psycopg
import pytest
from conftest import fake_embed, make_chunk

from assistant.store import save_page, vector_search


def save(db, page, chunks):
    save_page(db, page, chunks, [fake_embed(c.text) for c in chunks])


def test_nearest_chunk_comes_first(db):
    save(db, "a.md", [make_chunk("a.md#0", "the release branch is cut on thursday"), make_chunk("a.md#1", "every developer gets a laptop")])
    assert [c.id for c in vector_search(db, fake_embed("who gets a laptop"), ["all"])] == ["a.md#1", "a.md#0"]


def test_shorter_page_leaves_no_old_chunks(db):
    save(db, "a.md", [make_chunk("a.md#0", "one"), make_chunk("a.md#1", "two")])
    save(db, "b.md", [make_chunk("b.md#0", "other page")])
    save(db, "a.md", [make_chunk("a.md#0", "new")])
    save(db, "a.md", [make_chunk("a.md#0", "new")])
    assert db.execute("SELECT id, text FROM chunks ORDER BY id").fetchall() == [("a.md#0", "new"), ("b.md#0", "other page")]


def test_failure_keeps_the_old_version(db):
    save(db, "a.md", [make_chunk("a.md#0", "old")])
    with pytest.raises((psycopg.Error, ValueError)):
        save_page(db, "a.md", [make_chunk("a.md#0", "new"), make_chunk("a.md#1", "broken")], [fake_embed("new"), [1.0]])
    assert db.execute("SELECT text FROM chunks").fetchall() == [("old",)]


def test_groups_filter_and_full_result(db):
    secret = [make_chunk(f"s.md#{i}", "salary level three", groups=("finance",)) for i in range(20)]
    save(db, "s.md", secret)
    save(db, "a.md", [make_chunk("a.md#0", "salary review in april"), make_chunk("a.md#1", "laptop")])
    found = vector_search(db, fake_embed("salary level three"), ["all"], limit=2)
    assert [c.id for c in found] == ["a.md#0", "a.md#1"]
    assert vector_search(db, fake_embed("salary level three"), ["all", "finance"], limit=1)[0].page == "s.md"


def test_limit_and_strange_group_names(db):
    save(db, "a.md", [make_chunk(f"a.md#{i}", "laptop") for i in range(5)])
    assert len(vector_search(db, fake_embed("laptop"), ["all", "o'neil", "a,b", '"'], limit=3)) == 3


def test_outdated_pages_are_not_found(db):
    save(db, "old.md", [make_chunk("old.md#0", "release every four weeks", status="outdated")])
    assert vector_search(db, fake_embed("release every four weeks"), ["all"]) == []
