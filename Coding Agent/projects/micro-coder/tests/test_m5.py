from conftest import reply, script, tool

from microcoder.agent import Limits, run_agent, run_tool
from microcoder.policy import Policy

FIX = [
    reply(tool("run_tests")),
    reply(tool("read_file", path="calc.py")),
    reply(tool("edit_file", path="calc.py", old="a - b", new="a + b")),
    reply("Wrong sign. I changed it."),
]


def test_repairs_the_project(ws):
    lines = []
    result = run_agent(ws, "Repair add().", script(*FIX), log=lines.append)
    assert (result.status, result.steps, result.tokens_in, result.tokens_out) == ("done", 4, 400, 40)
    assert result.answer == "Wrong sign. I changed it." and len(lines) == 3 and lines[1].startswith("read_file")


def test_all_results_go_back_in_one_message(ws):
    two = reply(tool("list_files", id="a"), tool("read_file", id="b", path="nothing.py"))
    result = run_agent(ws, "x", script(two, *FIX))
    answers = result.messages[2]["content"]
    assert result.messages[1]["content"] is two.content and result.messages[2]["role"] == "user"
    assert [(a["type"], a["tool_use_id"], a["is_error"]) for a in answers] == [("tool_result", "a", False), ("tool_result", "b", True)]


def test_a_claim_is_checked(ws):
    result = run_agent(ws, "x", script(reply("All tests pass!")))
    assert (result.status, result.steps) == ("tests fail", 2)
    assert "test_add" in result.messages[2]["content"]


def test_a_second_chance_can_work(ws):
    assert run_agent(ws, "x", script(reply("Done!"), *FIX)).status == "done"


def test_limits(ws):
    different = [reply(tool("search", pattern=str(i))) for i in range(9)]
    assert run_agent(ws, "x", script(*different), limits=Limits(steps=5)).steps == 5
    assert run_agent(ws, "x", script(*different), limits=Limits(steps=5)).status == "step limit"
    result = run_agent(ws, "x", script(*different), limits=Limits(tokens=300))
    assert (result.status, result.steps) == ("token limit", 3)


def test_the_tools_of_the_last_step_do_not_run_over_the_token_limit(ws):
    lines = []
    different = [reply(tool("search", pattern=str(i))) for i in range(9)]
    run_agent(ws, "x", script(*different), limits=Limits(tokens=300), log=lines.append)
    assert len(lines) == 2


def test_policy_and_approval_reach_the_tools(ws):
    asked = []
    run_agent(ws, "x", script(*FIX), policy=Policy(ask_before_edit=True), approve=lambda name, arguments: asked.append(name))
    assert asked == ["edit_file"] and "a - b" in (ws.root / "calc.py").read_text()


def test_repeated_call(ws):
    result = run_agent(ws, "x", script(reply(tool("run_tests"))))
    assert (result.status, result.steps) == ("repeated call", 3)


def repeated(ws, call, results):
    """The status after 4 steps, when the tool gives these results."""
    left = iter(results)
    return run_agent(ws, "x", call, limits=Limits(steps=4), execute=lambda *arguments: (next(left), False)).status


def test_what_counts_as_repeated(ws):
    same = script(reply(tool("run_tests")))
    assert repeated(ws, same, ["1 failed in 1.02s", "1 failed in 0.98s", "1 failed in 12.40s", ""]) == "repeated call"
    assert repeated(ws, same, ["3 failed", "2 failed", "1 failed", "4 failed"]) == "step limit"
    other = script(*(reply(tool("search", pattern=p)) for p in "abcd"))
    assert repeated(ws, other, ["No matches."] * 4) == "step limit"


def test_other_stop_reasons(ws):
    assert run_agent(ws, "x", script(reply("I can", stop="max_tokens"))).status == "stopped: max_tokens"
    assert run_agent(ws, "x", script(reply("", stop="refusal"))).status == "stopped: refusal"


def test_run_tool_never_raises(ws):
    no = lambda name, arguments: False  # noqa: E731
    assert run_tool(ws, Policy(), "read_file", {"path": "../x"}, no)[1] is True
    assert run_tool(ws, Policy(), "read_file", {}, no)[1] is True
    assert run_tool(ws, Policy(), "read_file", {"path": "calc.py", "color": "red"}, no)[1] is True
    assert run_tool(ws, Policy(), "run_command", {"argv": ["ls"]}, no)[1] is True
    for path in ("calc.py/x", "a\0b", "x" * 300, 5):
        assert run_tool(ws, Policy(), "read_file", {"path": path}, no)[1] is True
    assert run_tool(ws, Policy(), "create_file", {"path": "calc.py/x", "text": "x"}, no)[1] is True
    text, failed = run_tool(ws, Policy(), "run_tests", {}, no)
    assert failed and "test_add" in text


def test_approval(ws):
    run_tool(ws, Policy(), "read_file", {"path": "calc.py"}, lambda n, a: False)
    edit = {"path": "calc.py", "old": "a - b", "new": "a + b"}
    asked = []
    assert run_tool(ws, Policy(ask_before_edit=True), "edit_file", edit, lambda n, a: False)[1] is True
    assert run_tool(ws, Policy(ask_before_edit=True), "edit_file", edit, lambda n, a: asked.append((n, a)) or True)[1] is False
    assert asked == [("edit_file", edit)]
