"""Milestone 4: your cases."""
import json

import pytest
from fake_server import FakeServer
from helpers import CASE, config, target

from localbench import quality, runner, store


def test_case_passes_and_fails():
    with FakeServer(answers={"17*23": "The result is 391"}) as server:
        row = quality.run_case(target(server.base), CASE)
        assert (row["passed"], row["reasons"], row["answer"]) == (True, [], "The result is 391")
        row = quality.run_case(target(server.base), {**CASE, "checks": [{"type": "exact", "value": "391"}]})
        assert row["passed"] is False and row["reasons"]


def test_version_follows_the_content():
    other = {**CASE, "id": "calc-2"}
    assert quality.version([CASE, other]) == quality.version([other, CASE])
    assert quality.version([CASE]) != quality.version([{**CASE, "prompt": "What is 17*24?"}])
    assert quality.version([CASE]) != quality.version([{**CASE, "checks": [{"type": "number", "value": 1}]}])


def test_same_id_twice(tmp_path):
    path = tmp_path / "cases.jsonl"
    path.write_text((json.dumps(CASE) + "\n") * 2)
    with pytest.raises(ValueError):
        quality.load_cases(path)


def test_quality_run(tmp_path):
    (tmp_path / "cases.jsonl").write_text(json.dumps(CASE) + "\n")
    with FakeServer(answers={"17*23": "391"}) as server:
        plan = config(tmp_path, target(server.base), cases="cases.jsonl", case_repeats=3)
        runner.run(plan, tmp_path / "r.jsonl", only="quality", say=lambda text: None)
    rows = [row for row in store.read(tmp_path / "r.jsonl") if row["kind"] == "quality"]
    assert [row["run"] for row in rows] == [1, 2, 3] and all(row["passed"] for row in rows)
