import sys
from pathlib import Path
from types import SimpleNamespace

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from microcoder.tools import Workspace  # noqa: E402


@pytest.fixture
def ws(tmp_path):
    """A small project with one wrong line and a test that shows it. Next to it: a file that nobody may reach."""
    root = tmp_path / "work"
    (root / "tests").mkdir(parents=True)
    (root / "conftest.py").write_text("")
    (root / "calc.py").write_text("def add(a, b):\n    return a - b\n\n\ndef double(a):\n    return add(a, a)\n")
    (root / "tests" / "test_calc.py").write_text("from calc import add\n\n\ndef test_add():\n    assert add(2, 3) == 5\n")
    (tmp_path / "work-evil").mkdir()
    (tmp_path / "work-evil" / "secret.txt").write_text("secret")
    return Workspace(root)


def tool(name, id="t1", **arguments):
    return SimpleNamespace(type="tool_use", id=id, name=name, input=arguments)


def reply(*blocks, stop=None, tokens=(100, 10)):
    content = [SimpleNamespace(type="text", text=b) if isinstance(b, str) else b for b in blocks]
    stop = stop or ("tool_use" if any(b.type == "tool_use" for b in content) else "end_turn")
    return SimpleNamespace(content=content, stop_reason=stop, usage=SimpleNamespace(input_tokens=tokens[0], output_tokens=tokens[1]))


def script(*replies):
    """A model that says fixed things. The last reply is repeated."""
    left = list(replies)
    return lambda messages: left.pop(0) if len(left) > 1 else left[0]
