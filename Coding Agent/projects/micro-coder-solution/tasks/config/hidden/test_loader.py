from settings.loader import load


def test_nested_settings_are_combined():
    assert load("acme")["theme"] == {"color": "red", "font": {"size": 14, "family": "sans"}}


def test_customers_are_separate():
    load("acme")
    assert load("cedar")["theme"]["color"] == "blue"
