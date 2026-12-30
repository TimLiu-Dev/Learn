"""Milestone 5: an honest report."""
import pytest

from localbench import report
from localbench.stats import sign_test, wilson


def session(target, setup="s1"):
    return {"kind": "session", "target": target, "setup": setup, "time": "2026-12-28T10:00:00+01:00", "model": f"model of {target}", "machine": "m", "runtime": "r",
            "settings": "s", "options": {}, "version": None, "memory_gb": None}


def case(target, number, passed, run=1, setup="s1", version="v1", answer="text"):
    return {"key": f"{target}{number}{run}{setup}{version}", "kind": "quality", "target": target, "setup": setup, "case": f"c{number}", "category": "extract" if number % 2 else "code",
            "cases_version": version, "run": run, "passed": passed, "reasons": [] if passed else ["wrong"], "answer": answer}


def speed(target, ttft, run):
    return {"key": f"{target}speed{run}", "kind": "speed", "target": target, "setup": "s1", "prompt_tokens": 100, "write_tokens": 20, "run": run,
            "read": 100, "cached": 0, "written": 20, "ttft": ttft, "write_speed": 50.0, "read_speed": 200.0}


def test_stats():
    assert [round(x, 3) for x in wilson(24, 30)] == [0.627, 0.905]
    assert sign_test(0, 6) == pytest.approx(0.03125)


def test_median_and_range():
    summary = report.summarize([session("a"), speed("a", 0.2, 1), speed("a", 0.9, 2), speed("a", 0.3, 3)])
    assert summary["speed"][0]["ttft"] == {"median": 0.3, "low": 0.2, "high": 0.9, "runs": 3}


def test_interval_counts_cases_not_runs():
    rows = [session("a")] + [case("a", number, number < 8, run) for number in range(10) for run in (1, 2, 3)]
    quality = report.summarize(rows)["quality"][0]
    assert (quality["cases"], quality["repeats"], quality["rate"]) == (10, 3, pytest.approx(0.8))
    assert (quality["low"], quality["high"]) == pytest.approx(wilson(8, 10)), "30 runs of 10 cases are not 30 cases"


def test_pairs():
    rows = [session("a"), session("b")] + [case("a", n, True) for n in range(20)] + [case("b", n, n >= 7) for n in range(20)]
    pair = report.summarize(rows)["pairs"][0]
    assert (pair["a"], pair["better"], pair["worse"], pair["cases"]) == ("a", 7, 0, 20)
    assert pair["p"] == pytest.approx(0.015625) and pair["difference"] == pytest.approx(0.35) and pair["low"] > 0


def test_old_settings_and_old_cases_are_left_out():
    rows = [session("a", "old"), case("a", 1, False, setup="old"), session("a", "new"), case("a", 1, False, setup="new", version="v1"), case("a", 1, True, setup="new", version="v2")]
    summary = report.summarize(rows)
    assert (summary["quality"][0]["rate"], summary["quality"][0]["cases"], summary["cases_version"]) == (1, 1, "v2")


def test_errors_are_reported():
    broken = {"key": "x", "kind": "quality", "target": "a", "setup": "s1", "case": "c9", "category": "code", "cases_version": "v1", "run": 1, "error": "HTTP 500"}
    summary = report.summarize([session("a"), case("a", 1, True), broken])
    assert summary["errors"] == 1 and summary["quality"][0]["cases"] == 1
    assert "not in the tables: 1" in report.markdown(summary)


def test_model_text_cannot_change_the_page():
    rows = [session("a"), case("a", 1, False, answer="<script>alert(1)</script>")]
    page = report.html(report.summarize(rows))
    assert "<script" not in page and "&lt;script&gt;" in page


def test_both_formats_show_the_interval():
    summary = report.summarize([session("a")] + [case("a", n, n < 24) for n in range(30)])
    for text in (report.markdown(summary), report.html(summary)):
        assert "80%" in text and "63% to 90%" in text
