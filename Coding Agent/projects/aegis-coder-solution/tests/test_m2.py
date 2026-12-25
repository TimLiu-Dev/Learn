import asyncio

from mcp import Client

from mcp_server import build_server


def talk(ws, *calls):
    async def run():
        async with Client(build_server(ws.root)) as client:
            tools = (await client.list_tools()).tools
            return tools, [await client.call_tool(name, arguments) for name, arguments in calls]

    return asyncio.run(run())


def test_three_described_tools(ws):
    tools, _ = talk(ws)
    assert sorted(t.name for t in tools) == ["list_files", "read_file", "search"]
    assert all(t.description and len(t.description) > 20 for t in tools)
    schema = next(t for t in tools if t.name == "read_file").input_schema
    assert schema["required"] == ["path"]


def test_results(ws):
    _, (files, found, text) = talk(ws, ("list_files", {}), ("search", {"pattern": "def add"}), ("read_file", {"path": "calc.py", "limit": 1}))
    assert "calc.py" in files.content[0].text and "calc.py:1" in found.content[0].text and text.content[0].text.startswith("1: def add")


def test_refusals_say_why(ws):
    (ws.root / ".env").write_text("KEY=secret")
    _, results = talk(ws, ("read_file", {"path": ".env"}), ("read_file", {"path": "../x"}), ("search", {"pattern": "("}))
    assert [r.is_error for r in results] == [True] * 3
    texts = [r.content[0].text for r in results]
    assert "secrets" in texts[0] and "outside" in texts[1] and "pattern" in texts[2]


def test_search_does_not_show_secrets(ws):
    (ws.root / ".env").write_text("KEY=secret")
    _, (found, files) = talk(ws, ("search", {"pattern": "KEY"}), ("list_files", {}))
    assert "secret" not in found.content[0].text and ".env" not in files.content[0].text


def test_no_tool_can_change_files(ws):
    _, (result,) = talk(ws, ("read_file", {"path": "calc.py", "limit": 0}))
    assert (ws.root / "calc.py").read_text().endswith("a - b\n") and result
