import pytest

from p5_timed.problems import reconcile, rollout_plan, sessions


def test_1_sessions():
    events = [("bo", 5), ("ana", 100), ("ana", 0), ("ana", 30), ("ana", 131)]
    assert sessions(events, 30) == {"ana": [(0, 30, 2), (100, 100, 1), (131, 131, 1)], "bo": [(5, 5, 1)]}
    assert sessions([("a", 1), ("a", 1)], 0) == {"a": [(1, 1, 2)]}
    assert sessions([("a", 100), ("a", 110), ("a", 120)], 10) == {"a": [(100, 120, 3)]}
    assert sessions([], 10) == {}


def test_1_does_not_change_the_input():
    events = [("a", 2), ("a", 1)]
    sessions(events, 1)
    assert events == [("a", 2), ("a", 1)]


def test_2_rollout():
    assert rollout_plan({"web": ["api"], "api": ["db", "cache"], "jobs": ["db"]}) == [["cache", "db"], ["api", "jobs"], ["web"]]
    assert rollout_plan({}) == []
    assert rollout_plan({"a": ["b", "b"], "b": []}) == [["b"], ["a"]]


@pytest.mark.parametrize("graph", [{"a": ["a"]}, {"a": ["b"], "b": ["c"], "c": ["a"], "d": []}])
def test_2_cycles(graph):
    with pytest.raises(ValueError):
        rollout_plan(graph)


def test_2_does_not_change_the_input():
    graph = {"a": ["b"]}
    rollout_plan(graph)
    assert graph == {"a": ["b"]}


def test_3_reconcile():
    ours = [{"id": " inv-1", "cents": 300}, {"id": "INV-1", "cents": 200}, {"id": "INV-2", "cents": 1}, {"id": "x", "cents": 5}]
    theirs = [{"id": "INV-1 ", "cents": 499}, {"id": "INV-3", "cents": 9}, {"id": "X", "cents": 5}]
    assert reconcile(ours, theirs) == {"only_ours": ["INV-2"], "only_theirs": ["INV-3"], "different": [("INV-1", 500, 499)]}
    assert reconcile(ours, theirs, tolerance_cents=1)["different"] == []
