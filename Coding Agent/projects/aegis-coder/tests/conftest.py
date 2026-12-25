import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import base  # noqa: E402, F401
from anthropic.types import Message  # noqa: E402
from microcoder.tools import Workspace  # noqa: E402


@pytest.fixture
def ws(tmp_path):
    root = tmp_path / "work"
    (root / "tests").mkdir(parents=True)
    (root / "conftest.py").write_text("")
    (root / "calc.py").write_text("def add(a, b):\n    return a - b\n")
    (root / "tests" / "test_calc.py").write_text("from calc import add\n\n\ndef test_add():\n    assert add(2, 3) == 5\n")
    return Workspace(root)


def tool(name, id="t1", **arguments):
    return {"type": "tool_use", "id": id, "name": name, "input": arguments}


def reply(*blocks, tokens=100):
    content = [{"type": "text", "text": b} if isinstance(b, str) else b for b in blocks]
    stop = "tool_use" if any(b["type"] == "tool_use" for b in content) else "end_turn"
    return Message.model_validate({"id": "m", "type": "message", "role": "assistant", "model": "test", "content": content, "stop_reason": stop, "stop_sequence": None, "usage": {"input_tokens": tokens, "output_tokens": 10}})
