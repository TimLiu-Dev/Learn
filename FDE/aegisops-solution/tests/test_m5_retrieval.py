import pytest

from services.rag_mcp.chunking import Chunk, chunk_markdown
from services.rag_mcp.index_docs import index_all
from services.rag_mcp.retrieval import hybrid_search, index_document

EVERYONE = ["group:all"]


def test_sections_carry_their_heading_path():
    chunks = chunk_markdown(
        "d", "Guide", "Intro.\n\n## Refunds\n\nText.\n\n### Express\n\n14 days.\n\n## Other\n\nEnd."
    )
    assert chunks == [
        Chunk("d#1", "Guide", "Intro."),
        Chunk("d#2", "Guide > Refunds", "Text."),
        Chunk("d#3", "Guide > Refunds > Express", "14 days."),
        Chunk("d#4", "Guide > Other", "End."),
    ]


def test_empty_sections_are_skipped_and_heading_may_touch_its_text():
    assert chunk_markdown("d", "T", "") == []
    assert chunk_markdown("d", "T", "## Empty\n\n## Full\nText.") == [Chunk("d#1", "T > Full", "Text.")]


def test_long_sections_split_between_blocks_only():
    table = "| Type | Days |\n|---|---|\n" + "\n".join(f"| kind {n} | {n} |" for n in range(20))
    chunks = chunk_markdown("d", "T", f"{'a' * 60}\n\n{'b' * 30}\n\n{table}\n\nshort", max_chars=100)
    assert [chunk.body for chunk in chunks] == [f"{'a' * 60}\n\n{'b' * 30}", table, "short"]


@pytest.fixture
def docs(conn, embedder):
    index_all(conn, embedder)


@pytest.mark.parametrize(
    ("question", "section"),
    [
        ("How long is the refund window for express freight?", "Refund Policy > Refund windows"),
        ("What does WEBHOOK_REJECTED mean?", "Incident Runbook > Webhook signature failures"),
        ("Who approves a refund above $5,000?", "Refund Policy > High value refunds"),
    ],
)
def test_the_right_section_is_found_first(conn, embedder, docs, question, section):
    found = hybrid_search(conn, embedder, "acme_logistics", EVERYONE, question)
    assert found[0]["section"] == section
    assert set(found[0]) == {"chunk_id", "doc_id", "section", "body", "score"}


def test_scores_are_reciprocal_rank_fusion(conn, embedder):
    index_document(
        conn,
        embedder,
        "acme_logistics",
        "d",
        [Chunk("d#1", "T", "pallet"), Chunk("d#2", "T", "crane")],
        EVERYONE,
    )
    found = hybrid_search(conn, embedder, "acme_logistics", EVERYONE, "pallet")
    assert [(c["chunk_id"], round(c["score"], 6)) for c in found] == [
        ("d#1", round(2 / 61, 6)),  # first in both searches
        ("d#2", round(1 / 62, 6)),  # second by meaning, absent by words
    ]


def test_odd_questions_do_not_crash(conn, embedder, docs):
    for question in ["the of and", "!!!", "it's & | :* (", "\u2603"]:
        assert isinstance(hybrid_search(conn, embedder, "acme_logistics", EVERYONE, question), list)


def test_top_k_is_respected(conn, embedder, docs):
    assert len(hybrid_search(conn, embedder, "acme_logistics", EVERYONE, "refund", top_k=2)) == 2


def test_new_version_removes_old_chunks(conn, embedder):
    index_document(
        conn, embedder, "acme_logistics", "d", chunk_markdown("d", "T", "old\n\n## A\n\nold too"), EVERYONE
    )
    index_document(conn, embedder, "acme_logistics", "d", chunk_markdown("d", "T", "new"), EVERYONE)
    assert [c["body"] for c in hybrid_search(conn, embedder, "acme_logistics", EVERYONE, "old")] == ["new"]


def test_other_tenants_documents_are_never_found(conn, embedder, docs):
    found = hybrid_search(
        conn, embedder, "acme_logistics", EVERYONE, "BATCH_422 overpayments audit", top_k=50
    )
    assert found and all(not c["doc_id"].startswith("claims") for c in found)


def test_other_tenants_better_matches_do_not_push_ours_out(conn, embedder):
    """The tenant filter belongs inside both searches. After LIMIT 20 it would leave nothing here."""
    theirs = [Chunk(f"x#{n}", "T", "pallet") for n in range(40)]
    index_document(conn, embedder, "globex_health", "x", theirs, EVERYONE)
    index_document(conn, embedder, "acme_logistics", "d", [Chunk("d#1", "T", "pallet crane")], EVERYONE)
    found = hybrid_search(conn, embedder, "acme_logistics", EVERYONE, "pallet")
    assert [(c["chunk_id"], round(c["score"], 6)) for c in found] == [("d#1", round(2 / 61, 6))]


def test_two_tenants_may_use_the_same_document_id(conn, embedder):
    for tenant in ("globex_health", "acme_logistics"):
        index_document(conn, embedder, tenant, "d", [Chunk("d#1", "T", "pallet")], EVERYONE)
    assert conn.execute("SELECT count(*) AS n FROM doc_chunks").fetchone()["n"] == 2


def test_the_word_search_keeps_the_best_matches(conn, embedder):
    chunks = [Chunk(f"d#{n:02}", "T", "pallet") for n in range(30)] + [Chunk("d#99", "T", "pallet crane")]
    index_document(conn, embedder, "acme_logistics", "d", chunks, EVERYONE)
    best = hybrid_search(conn, embedder, "acme_logistics", EVERYONE, "pallet crane")[0]
    assert (best["chunk_id"], round(best["score"], 6)) == ("d#99", round(2 / 61, 6))
