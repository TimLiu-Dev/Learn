from settings.loader import load


def test_two_levels_and_removal():
    assert load("birch") == {"theme": {"color": "blue", "font": {"size": 18, "family": "sans"}}, "features": ["search"]}


def test_results_are_independent():
    first = load("cedar")
    first["theme"]["font"]["size"] = 99
    first["features"].append("x")
    assert load("cedar")["theme"]["font"]["size"] == 14 and load("cedar")["features"] == ["search"]
    load("acme")["features"].append("y")
    assert load("acme")["features"] == ["search", "export"]
