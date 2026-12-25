import pytest

from repo_map import draw, links, parse, rank, repo_map, tokens

FILES = [
    parse("app.py", "from store import Store\nfrom log import write\n\ndef main():\n    write('start')\n    Store().save()\n"),
    parse("log.py", "def write(text):\n    print(text)\n"),
    parse("store.py", "from log import write\n\nclass Store:\n    def save(self):\n        write('x')\n        write('y')\n"),
]


def test_nodes_are_files():
    graph = links(FILES)
    assert set(graph) == {"app.py", "log.py", "store.py"}
    assert set(graph["app.py"]) == {"store.py", "log.py"} and graph["log.py"] == {}


def test_weights():
    graph = links(FILES)
    assert graph["store.py"]["log.py"] == pytest.approx(3**0.5)
    both = links([parse("a.py", "def get(): pass"), parse("b.py", "def get(): pass"), parse("c.py", "get()\nget()\nget()\nget()")])
    assert both["c.py"] == {"a.py": 1.0, "b.py": 1.0} and both["a.py"] == {}


def test_rank_keeps_the_sum_and_likes_used_files():
    values = rank(links(FILES))
    assert sum(values.values()) == pytest.approx(1)
    assert values["log.py"] > values["store.py"] > values["app.py"]
    assert rank({}) == {}


def test_start_files_count_more():
    graph = links(FILES)
    assert rank(graph, {"app.py": 1})["app.py"] > rank(graph)["app.py"]
    assert rank(graph, {"unknown.py": 3}) == rank(graph)


def test_a_file_without_links_gives_only_to_the_start_files():
    values = rank({"used.py": {}, "start.py": {"used.py": 1}, "other.py": {}}, {"start.py": 1})
    assert values["other.py"] == 0 and sum(values.values()) == pytest.approx(1)


def test_equal_values_are_ordered_by_path():
    assert [line for line in draw(FILES[::-1], {}).splitlines() if not line.startswith(" ")] == ["app.py", "log.py", "store.py"]


def test_draw():
    values = {"log.py": 0.5, "store.py": 0.3, "app.py": 0.2}
    assert draw(FILES, values) == "log.py\n  1: def write(text):\nstore.py\n  3: class Store:\n  4: def save(self):\napp.py\n  4: def main():"


def test_budget_is_never_exceeded():
    values = {"log.py": 0.5, "store.py": 0.3, "app.py": 0.2}
    for budget in range(0, 50):
        text = draw(FILES, values, budget)
        assert tokens(text) <= budget
        assert draw(FILES, values).startswith(text), "it did not stop at the first line that does not fit"
        assert not text or text.splitlines()[-1].startswith("  ")


def test_kotlin_and_the_task(tmp_path):
    (tmp_path / "Cart.kt").write_text("class Cart {\n  fun total(): Int = 0\n}\nfun String.toCents(): Int = 1\nobject Shop\n")
    (tmp_path / "Main.kt").write_text("fun main() { println(Cart().total()) }\n")
    text = repo_map(tmp_path, "The function total is wrong")
    assert text.startswith("Cart.kt\n  1: class Cart {\n  2: fun total(): Int = 0\n  4: fun String.toCents()")
    assert "5: object Shop" in text and "1: fun main()" in text
