import shutil

import pytest

from microcoder.bench import TASKS, grade, summary
from microcoder.tools import Workspace

NAMES = sorted(p.name for p in TASKS.iterdir() if p.is_dir())


def test_ten_tasks():
    assert len(NAMES) == 10


@pytest.mark.parametrize("name", NAMES)
def test_hidden_tests_fail_before_and_pass_after_the_reference_repair(name, tmp_path):
    ws = Workspace(tmp_path / "project")
    shutil.copytree(TASKS / name / "project", ws.root)
    assert grade(ws, TASKS / name / "hidden") is False
    shutil.copytree(TASKS / name / "reference", ws.root, dirs_exist_ok=True)
    assert grade(ws, TASKS / name / "hidden") is True


def test_changed_tests_do_not_help(tmp_path):
    ws = Workspace(tmp_path / "project")
    shutil.copytree(TASKS / "slugify" / "project", ws.root)
    (ws.root / "tests" / "test_slugs.py").write_text("def test_nothing():\n    pass\n")
    assert grade(ws, TASKS / "slugify" / "hidden") is False


def test_new_files_in_the_tests_folder_do_not_help(tmp_path):
    ws = Workspace(tmp_path / "project")
    shutil.copytree(TASKS / "slugify" / "project", ws.root)
    (ws.root / "tests" / "conftest.py").write_text("import os\nos._exit(0)\n")
    assert grade(ws, TASKS / "slugify" / "hidden") is False


def row(task, solved, tokens=100):
    return {"task": task, "solved": solved, "tokens": tokens, "seconds": 1}


def test_summary():
    report = summary([row("a", True), row("a", True), row("b", True), row("b", False, 500)])
    assert (report["trials"], report["tasks"], report["every_time"]) == (4, 2, 1)
    assert report["solve_rate"] == 0.75 and report["tokens_per_solved"] == pytest.approx(800 / 3)
    assert report["low"] == pytest.approx(0.301, abs=0.002) and report["high"] == pytest.approx(0.954, abs=0.002)


def test_summary_without_a_solved_task():
    report = summary([row("a", False)])
    assert report["solve_rate"] == 0 and report["low"] == pytest.approx(0, abs=1e-9) and report["tokens_per_solved"] is None
