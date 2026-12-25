from evals import run_evals
from evals.metrics import recall_at_k, reciprocal_rank
from evals.run_evals import (
    HERE,
    evaluate_retrieval,
    read_jsonl,
)
from services.rag_mcp.index_docs import index_all


def test_recall():
    assert recall_at_k(["a", "b", "c"], {"a", "c"}, 2) == 0.5
    assert recall_at_k(["a", "a"], {"a", "b"}, 5) == 0.5  # finding one chunk twice is not finding two
    assert recall_at_k([], {"a"}, 5) == 0


def test_reciprocal_rank():
    assert reciprocal_rank(["x", "a", "b"], {"a", "b"}) == 0.5
    assert reciprocal_rank(["x"], {"a"}) == 0


def test_retrieval_is_measured_on_the_real_search(conn, embedder):
    index_all(conn, embedder)
    questions = [
        {"id": "ok", "tenant_id": "acme_logistics", "principals": ["group:all"],
         "question": "WEBHOOK_REJECTED signature", "relevant_sections": ["Incident Runbook > Webhook signature failures"]},
        {"id": "other_company", "tenant_id": "acme_logistics", "principals": ["group:all"],
         "question": "BATCH_422", "relevant_sections": ["Claims Guide > Rejected batches"]},
        {"id": "nothing", "tenant_id": "acme_logistics", "principals": ["group:all"],
         "question": "Norway", "relevant_sections": []},
    ]  # fmt: skip
    assert evaluate_retrieval(conn, embedder, questions) == {
        "questions": 2, "recall": 0.5, "mrr": 0.5, "missed": ["other_company"],
    }  # fmt: skip


def test_golden_questions_point_to_real_sections(conn, embedder):
    index_all(conn, embedder)
    sections = {row["section"] for row in conn.execute("SELECT section FROM doc_chunks").fetchall()}
    for question in read_jsonl(HERE / "golden.jsonl"):
        assert set(question["relevant_sections"]) <= sections, question["id"]


def test_the_search_gets_k_and_the_person_of_the_question(monkeypatch):
    seen = []

    def fake_search(conn, embedder, tenant_id, principals, question, top_k=5):
        seen.append((tenant_id, principals, question, top_k))
        return []

    monkeypatch.setattr(run_evals, "hybrid_search", fake_search)
    question = {"id": "a", "tenant_id": "t", "principals": ["p"], "question": "q", "relevant_sections": ["s"]}
    assert evaluate_retrieval(None, None, [question], k=9)["missed"] == ["a"]
    assert seen == [("t", ["p"], "q", 9)]
