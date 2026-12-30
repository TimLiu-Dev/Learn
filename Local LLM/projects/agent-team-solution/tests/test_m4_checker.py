"""Milestone 4: a checker with a clean context."""
import json

from agent_team.files import Files
from agent_team.team import Team, visible_problems

PROBLEM = json.dumps({"problems": [{"problem": "The year is wrong", "file": "a.md", "quote": "born in 1990"}]})
GOOD = "# Report\n\nAll [a.md].\n\nANSWER: 1990"


def test_visible_problems(config):
    files = Files(config.docs, config.output)
    assert visible_problems(GOOD, files) == []
    assert visible_problems("**ANSWER:** 5", files) == []
    assert len(visible_problems("All is fine [a.md] [ghost.md]", files)) == 2


def test_second_try(config, fake):
    fake.says["writer"], fake.says["checker"] = ["# Report\n\nANSWER: 1991", GOOD], [PROBLEM, '{"problems": []}']
    result = Team(config).start("one", "When?")
    assert (result["status"], result["report"]) == ("done", GOOD)
    second = fake.prompts["writer"][1][-1]["content"]
    assert "The year is wrong" in second and "ANSWER: 1991" in second


def test_clean_context(config, fake):
    """The checker sees the question and the report, not the plan and not the reports of the workers."""
    Team(config).start("one", "When?")
    text = json.dumps(fake.prompts["checker"][0])
    assert "When?" in text and "ANSWER: 42" in text and "was read" not in text and "Read b.md" not in text


def test_complaint_without_proof(config, fake):
    fake.says["checker"] = PROBLEM.replace("1990", "1890")
    """The writer does not get it, because it may be invented. But the reader sees it, because it may be right."""
    assert Team(config).start("one", "When?")["status"] == "unchecked"
    assert fake.asked.count("writer") == 1
    assert "without a proof: The year is wrong" in (config.output / "one.md").read_text()


def test_it_gives_up(config, fake):
    fake.says["checker"] = PROBLEM
    result = Team(config).start("one", "When?")
    assert fake.asked.count("writer") == 2 and result["status"] == "open_problems"
    assert "The year is wrong" in (config.output / "one.md").read_text(), "the reader must see what is still open"


def test_checker_that_does_not_finish(config, fake):
    """Not checked is not the same as right. And it is no reason to write again."""
    fake.says["checker"] = "I think it is fine."
    result = Team(config).start("one", "When?")
    assert result["status"] == "unchecked" and fake.asked.count("writer") == 1
    assert "Nobody checked" in (config.output / "one.md").read_text()
