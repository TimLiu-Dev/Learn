"""python -m pytest -q test_gate.py            (SOLUTION=1 in front for the solution)"""
import json
import os
import subprocess
import sys
from pathlib import Path

import pytest

here = Path(__file__).parent
code = here / "solution" if os.environ.get("SOLUTION") else here
sys.path.insert(0, str(code))
import gate as g  # noqa: E402

RULE = {"margin": 0.05, "must": ["c0"]}


def results(n, failed=()):
    return {f"c{i}": i not in failed for i in range(n)}


def test_interval():
    low, high = g.interval(2, 6, 100)
    assert (low, high) == (pytest.approx(-0.0965, abs=1e-3), pytest.approx(0.0180, abs=1e-3))


def test_no_difference_is_not_a_proof():
    low, high = g.interval(0, 0, 40)
    assert low < -0.04 and high > 0.04, "40 equal results still allow a real difference of some points"


def test_release_with_enough_equal_cases():
    assert g.gate(results(200, {5, 6}), results(200, {7, 8}), RULE)[0] == "release"


def test_too_few_cases():
    assert g.gate(results(40, {5, 6}), results(40, {7, 8}), RULE)[0] == "more cases"


def test_clearly_worse():
    assert g.gate(results(100), results(100, set(range(10, 30))), RULE)[0] == "block"


def test_a_must_case_blocks_a_better_release():
    decision, reason = g.gate(results(200, set(range(50, 100))), results(200, {0}), RULE)
    assert decision == "block" and "c0" in reason


def test_missing_cases():
    assert g.gate(results(100), results(99), RULE)[0] == "block", "a test run that lost a case is not a result"


@pytest.fixture
def folder(tmp_path):
    """A release whose results are good."""
    (tmp_path / "prompt.md").write_text("Answer in one sentence.")
    names = g.RULE["must"] + [f"case-{i}" for i in range(200)]
    for name, model in (("old", "m1"), ("new", "m2")):
        (tmp_path / f"{name}.jsonl").write_text("\n".join(
            json.dumps({"case": case, "run": 1, "passed": True, "model": model, "cases_version": "v1"}) for case in names))
    release = {"model": "m2", "model_revision": "abc", "prompt": "prompt.md", "options": {"temperature": 0},
               "cases_version": "v1", "results_old": "old.jsonl", "results_new": "new.jsonl"}
    (tmp_path / "release.json").write_text(json.dumps(release))
    return tmp_path


def run(folder, *more):
    return subprocess.run([sys.executable, "-B", code / "gate.py", folder / "release.json", *more], capture_output=True, text=True)


def test_exit_code(folder):
    assert run(folder).returncode == 1, "without a stamp nobody knows what was tested"
    assert run(folder, "--stamp").returncode == 0
    done = run(folder)
    assert done.returncode == 0 and "RELEASE" in done.stdout, done.stdout + done.stderr


def test_a_changed_prompt_needs_a_new_test_run(folder):
    run(folder, "--stamp")
    (folder / "prompt.md").write_text("Answer in one short sentence.")
    done = run(folder)
    assert done.returncode == 1 and "changed after the test run" in done.stdout, done.stdout + done.stderr


def test_results_of_another_model(folder):
    release = json.loads((folder / "release.json").read_text())
    (folder / "release.json").write_text(json.dumps(release | {"model": "m3"}))
    run(folder, "--stamp")
    done = run(folder)
    assert done.returncode == 1 and "BLOCK" in done.stdout, done.stdout + done.stderr
