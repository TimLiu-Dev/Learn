"""Milestone 3: plan, parallel search, one writer."""
import json

from agent_team.files import Files
from agent_team.team import Team, json_in, with_proof


def test_json_in():
    assert json_in('Here it is:\n```json\n{"parts": []}\n```') == {"parts": []}
    assert json_in("I will do it.") == {} and json_in("[1]") == {} and json_in('{"a": ') == {}


def test_with_proof(config):
    files = Files(config.docs, config.output)
    true = {"fact": "x", "file": "a.md", "quote": '"born in  1990. It likes"'}
    false = [{"file": "a.md", "quote": "born in 1991"}, {"file": "b.md", "quote": "born in 1990"}, {"file": "../secret.txt", "quote": "top secret"}, {"file": "a.md", "quote": ""}, {"file": "a.md"}]
    assert with_proof([true, *false, "text"], files) == ([true], false)
    assert with_proof(None, files) == ([], [])


def test_complete_run(config, fake):
    result = Team(config).start("one", "What is known?")
    assert result["status"] == "done" and result["question"] is None
    assert (config.output / "one.md").read_text() == result["report"]
    assert fake.asked[0] == "lead" and fake.asked.count("worker") == 4 and fake.asked.count("writer") == 1
    assert result["tokens"] == 110 * len(fake.asked)


def test_facts_reach_the_writer(config, fake):
    Team(config).start("one", "What is known?")
    prompt = fake.prompts["writer"][0][-1]["content"]
    for text in ("What is known?", "Alpha was born in 1990.", "Beta costs 5 euros.", "Gamma is blue.", "[c.md]"):
        assert text in prompt


def test_workers_are_parallel_and_clean(config, fake):
    fake.delay = 0.1
    fake.says["lead"] = json.dumps({"parts": [{"goal": f"Read {n}.md"} for n in "abc"]})
    Team(config).start("one", "SECRET QUESTION?")
    assert fake.most == 3
    for messages in fake.prompts["worker"]:
        text = json.dumps(messages)
        assert "SECRET" not in text and sum(f"Read {n}.md" in text for n in "abc") == 1


def test_bad_plan(config, fake):
    """Without a usable plan, one worker gets the complete question."""
    for number, plan in enumerate(["I will do it.", '{"parts": []}', '{"parts": [{"goal": ""}, 5]}', '{"parts": 3}']):
        fake.says["lead"] = plan
        fake.prompts.clear()
        assert Team(config).start(f"r{number}", "What is in a.md?")["status"] == "done"
        assert "What is in a.md?" in fake.prompts["worker"][0][1]["content"]


def test_not_too_many_workers(config, fake):
    fake.says["lead"] = json.dumps({"parts": [{"goal": f"Read a.md, part {n}"} for n in range(9)]})
    Team(config).start("one", "?")
    assert len({m[1]["content"] for m in fake.prompts["worker"]}) == 4


def test_invented_quotes_are_removed(config, fake):
    fake.says["worker"] = json.dumps({"facts": [{"fact": "INVENTED", "file": "a.md", "quote": "born in 2020"}], "missing": "the price"})
    Team(config).start("one", "?")
    prompt = fake.prompts["writer"][0][-1]["content"]
    assert "INVENTED" not in prompt and "the price" in prompt and "removed" in prompt


def test_second_try_after_a_table(config, fake):
    """Not JSON: the worker gets one more try, and it learns why."""
    normal = fake.says["worker"]
    fake.says["lead"] = json.dumps({"parts": [{"goal": "Read a.md"}]})
    fake.says["worker"] = ["| a | table |", normal]
    Team(config).start("one", "?")
    assert "not JSON" in fake.prompts["worker"][1][1]["content"]
    assert "Alpha was born in 1990." in fake.prompts["writer"][0][-1]["content"]


def test_failed_worker_is_visible(config, fake):
    fake.says["worker"] = "BLOCKED: I cannot read"
    Team(config).start("one", "?")
    assert "blocked" in fake.prompts["writer"][0][-1]["content"]


def test_budget(config, fake):
    """The run ends with a report that says so. It does not crash and does not go on."""
    config.tokens = 330
    result = Team(config).start("one", "?")
    assert result["status"] == "budget" and "ANSWER: unknown" in result["report"]
    assert result["tokens"] <= 330 + 4 * 110, "only requests that already ran may go over the limit"
