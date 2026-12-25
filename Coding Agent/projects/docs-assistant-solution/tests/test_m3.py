import pytest
from conftest import fake_embed, make_chunk

from assistant.search import fuse, search
from assistant.store import save_page, word_search

A, B, C = (make_chunk(f"{n}.md#0", n) for n in "abc")


def save(db, *chunks):
    for c in chunks:
        save_page(db, c.page, [c], [fake_embed(c.text)])


def test_a_chunk_in_both_lists_wins():
    assert fuse([[A, B], [C, B]]) == [B, A, C]


def test_equal_scores_have_a_fixed_order():
    assert fuse([[B], [A]]) == fuse([[A], [B]]) == [A, B]


def test_the_position_counts():
    assert fuse([[C, A, B]]) == [C, A, B]
    assert fuse([[A, B, C], [B, C, A]]) == [B, A, C]


def test_empty_lists():
    assert fuse([[], []]) == [] and fuse([[], [A]]) == [A]


def test_word_search_finds_a_code_with_one_matching_word(db):
    save(db, make_chunk("a.md#0", "Error FH-4012 means a refused certificate"), make_chunk("b.md#0", "Drafts are kept"))
    assert [c.id for c in word_search(db, "What does FH-4012 mean?", ["all"])] == ["a.md#0"]


@pytest.mark.parametrize("question", ["", "???", "'; DROP TABLE chunks; --", 'a "quote', "or or or"])
def test_strange_questions_do_no_harm(db, question):
    save(db, make_chunk("a.md#0", "Drafts are kept"))
    word_search(db, question, ["all"])
    assert db.execute("SELECT count(*) FROM chunks").fetchone() == (1,)


def test_word_search_has_both_filters(db):
    save(db, make_chunk("s.md#0", "salary table", groups=("finance",)), make_chunk("o.md#0", "salary old", status="outdated"))
    assert word_search(db, "salary", ["all"]) == []


def test_word_search_has_an_order_and_a_limit(db):
    save(db, make_chunk("a.md#0", "The crash was long ago and nobody remembers it"), make_chunk("b.md#0", "crash rollout crash rollout"), make_chunk("c.md#0", "crash rollout"))
    assert word_search(db, "crash rollout", ["all"])[0].id == "b.md#0" and word_search(db, "crash rollout", ["all"])[-1].id == "a.md#0"
    assert len(word_search(db, "crash", ["all"], limit=2)) == 2


def test_search_uses_both(db):
    save(db, make_chunk("a.md#0", "Error FH-4012"), make_chunk("b.md#0", "laptop and monitor"))
    assert search(db, "FH-4012", ["all"], embed=fake_embed)[0].id == "a.md#0"
