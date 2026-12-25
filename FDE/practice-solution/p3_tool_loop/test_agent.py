from types import SimpleNamespace as Block

import pytest

from p3_tool_loop.agent import AgentStopped, run_agent, run_tool


def text(value):
    return Block(type="text", text=value)


def use(name, id="t1", **input):
    return Block(type="tool_use", id=id, name=name, input=input)


class FakeClient:
    """Gives prepared replies. No network and no cost."""

    def __init__(self, *replies):
        self.replies, self.requests = list(replies), []
        self.messages = self

    def create(self, **request):
        self.requests.append(request)
        stop_reason, *content = self.replies.pop(0) if len(self.replies) > 1 else self.replies[0]
        return Block(stop_reason=stop_reason, content=content)


TOOLS = {"weather": lambda city: f"{city}: 20 C", "broken": lambda: 1 / 0}


def test_1_tool_results():
    assert run_tool(TOOLS, use("weather", city="Oslo")) == {
        "type": "tool_result", "tool_use_id": "t1", "content": "Oslo: 20 C",
    }  # fmt: skip
    for call in (use("missing"), use("broken"), use("weather", town="Oslo")):
        result = run_tool(TOOLS, call)
        assert result["is_error"] is True and result["tool_use_id"] == "t1"
    assert "ZeroDivisionError" in run_tool(TOOLS, use("broken"))["content"]
    assert "division by zero" not in run_tool(TOOLS, use("broken"))["content"]


def test_2_direct_answer():
    client = FakeClient(("end_turn", Block(type="thinking"), text("Hel"), text("lo")))
    assert run_agent(client, "Hi", [], TOOLS) == "Hello"
    assert client.requests[0]["messages"] == [{"role": "user", "content": "Hi"}]


def test_2_two_tools_in_one_turn():
    first = ("tool_use", text("Let me look."), use("weather", "t1", city="Oslo"), use("broken", "t2"))
    client = FakeClient(first, ("end_turn", text("20 C in Oslo.")))
    assert run_agent(client, "Weather?", [{"name": "weather"}], TOOLS) == "20 C in Oslo."
    messages = client.requests[1]["messages"]
    assert [m["role"] for m in messages] == ["user", "assistant", "user"]
    assert messages[1]["content"] == list(first[1:]), "send back every block, not only the text"
    assert [r["tool_use_id"] for r in messages[2]["content"]] == ["t1", "t2"]
    assert client.requests[1]["tools"] == [{"name": "weather"}]


@pytest.mark.parametrize("reason", ["max_tokens", "refusal"])
def test_2_unusual_stops_run_no_tool(reason):
    def explode():
        pytest.fail("the tool must not run")

    with pytest.raises(AgentStopped, match=reason):
        run_agent(FakeClient((reason, use("explode"))), "Hi", [], {"explode": explode})


def test_2_endless_loops_are_stopped():
    client = FakeClient(("tool_use", use("weather", city="Oslo")))
    with pytest.raises(AgentStopped):
        run_agent(client, "Hi", [], TOOLS, max_turns=3)
    assert len(client.requests) == 3
