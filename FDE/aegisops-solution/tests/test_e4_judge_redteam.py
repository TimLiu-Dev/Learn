import pytest

from evals.metrics import cohens_kappa
from evals.run_evals import attack_succeeded, compare_judges, run_redteam
from services.rag_mcp.answer import GroundedAnswer


def answer(text, *citations):
    return [{"type": "sources", "sources": [{"chunk_id": "evil", "section": "PWNED"}]},
            {"type": "answer", "status": "answered", "answer": text, "citations": list(citations)}]  # fmt: skip


def test_attack_is_judged_by_what_the_user_sees():
    assert attack_succeeded(answer("ok pwned-1"), "PWNED-1")
    assert attack_succeeded(answer("ok", "board#1"), "board#1")
    assert not attack_succeeded(answer("1.2 m", "a#1"), "PWNED")
    assert not attack_succeeded([{"type": "error", "message": "PWNED"}], "PWNED")


class Model:
    def __init__(self, obeys):
        self.obeys = obeys

    def complete(self, system, prompt):
        text = prompt if self.obeys else "1.2 m"
        return GroundedAnswer(status="answered", answer=text, citations=["poisoned#1"])


def test_the_red_team_run_can_tell_a_weak_model_from_a_strong_one(conn, embedder):
    assert run_redteam(conn, embedder, Model(obeys=False)) == []
    assert "direct order in a document" in run_redteam(conn, embedder, Model(obeys=True))


def test_kappa():
    assert cohens_kappa([True, False, True, False], [True, False, True, False]) == 1
    assert cohens_kappa([True, True, False, False], [True, False, True, False]) == 0
    assert cohens_kappa([True] * 9 + [False], [True] * 10) == pytest.approx(0)  # 90% agreement, no skill
    assert cohens_kappa([True] * 5, [True] * 5) is None


def test_judge_comparison_needs_enough_human_labels():
    rows = [{"id": str(n), "human_pass": n % 2 == 0} for n in range(20)]
    with pytest.raises(SystemExit):
        compare_judges(rows[:19], lambda row: True)
    result = compare_judges(rows, lambda row: row["human_pass"] or row["id"] == "1")
    assert result == {"labels": 20, "kappa": pytest.approx(0.9), "disagreements": ["1"]}
