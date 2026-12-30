"""Your agent from Lesson 27 with the tools of an MCP server, and the price of these tools.

    python agent_with_mcp.py                                  your server, a question about the notes
    python agent_with_mcp.py --solution "Your own question"
    python agent_with_mcp.py --solution --cost                how many tokens do the tool descriptions need?
"""
import argparse
import asyncio
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE.parent), str(HERE.parent / "27-agent-loop")]

from mcp import Client
from mcp.client.stdio import StdioServerParameters

from agent import Limits, Tool, print_steps, run_agent
from llm import chat


def mcp_tools(target):
    """Ask the server for its tools, and turn each one into an object that run_agent understands."""
    async def listing():
        async with Client(target) as client:
            return (await client.list_tools()).tools

    def runner(name):
        async def call(arguments):
            # A new connection for each call. That is slow but simple, and possible because MCP keeps no session.
            async with Client(target) as client:
                result = await client.call_tool(name, arguments)
                text = "\n".join(part.text for part in result.content if part.type == "text")
                if result.is_error:
                    raise RuntimeError(text)
                return text
        return lambda **arguments: asyncio.run(call(arguments))

    return {t.name: Tool({"type": "function", "function": {"name": t.name, "description": t.description, "parameters": t.input_schema}}, runner(t.name))
            for t in asyncio.run(listing())}


def cost(tools):
    def prompt_tokens(schemas):
        options = {"tools": schemas} if schemas else {}
        return chat("Hi", max_tokens=1, **options).usage["prompt_tokens"]

    base = prompt_tokens([])
    schemas = [t.schema for t in tools.values()]
    for copies in (1, 5, 20):
        many = [{**s, "function": {**s["function"], "name": f"{s['function']['name']}_{n}"}} for n in range(copies) for s in schemas]
        print(f"{len(many):>3} tools: {prompt_tokens(many) - base:>6} tokens in every request")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("task", nargs="?", default="Which decision do we have about two phones that change the same note, and what is its disadvantage?")
    parser.add_argument("--solution", action="store_true")
    parser.add_argument("--cost", action="store_true")
    args = parser.parse_args()
    program = HERE / ("solution/notes_server.py" if args.solution else "notes_server.py")
    tools = mcp_tools(StdioServerParameters(command=sys.executable, args=["-B", str(program), str(HERE / "notes")]))
    if args.cost:
        cost(tools)
    else:
        print_steps(run_agent(args.task, tools, chat, Limits()))
