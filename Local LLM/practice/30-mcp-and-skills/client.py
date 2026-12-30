"""Test the notes server as a harness would use it: as a separate program.

    python client.py                      your server, over stdio
    python client.py --solution           the finished server
    python client.py --url http://127.0.0.1:8100/mcp    a server that already runs
    python client.py --show               also print what a model would see
"""
import argparse
import asyncio
import json
import shutil
import sys
import tempfile
from pathlib import Path

from mcp import Client
from mcp.client.stdio import StdioServerParameters

HERE = Path(__file__).resolve().parent
failed = 0


def check(sentence, ok, got=""):
    global failed
    failed += not ok
    print(f"{'✓' if ok else '✗'} {sentence}{'' if ok else f'   got: {got!r}'}")


async def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--solution", action="store_true")
    parser.add_argument("--url")
    parser.add_argument("--show", action="store_true")
    args = parser.parse_args()
    folder = Path(tempfile.mkdtemp()) / "notes"  # work on a copy
    shutil.copytree(HERE / "notes", folder)
    program = HERE / ("solution/notes_server.py" if args.solution else "notes_server.py")
    target = args.url or StdioServerParameters(command=sys.executable, args=["-B", str(program), str(folder)])

    async with Client(target) as client:
        async def call(tool, /, **arguments):
            result = await client.call_tool(tool, arguments)
            return result.is_error, "\n".join(part.text for part in result.content if part.type == "text")

        print(f"Protocol {client.protocol_version}, server {client.server_info.name}")
        tools = (await client.list_tools()).tools
        names = [tool.name for tool in tools]
        if args.show:
            for tool in tools:
                print(f"\n{tool.name}: {tool.description}\n{json.dumps(tool.input_schema)}")
            print()
        check("three tools are listed", sorted(names) == ["add_note", "read_note", "search_notes"], names)
        check("every tool has a description", all(tool.description for tool in tools))

        error, text = await call("search_notes", words="OFFLINE phones")
        check("search finds the two notes with both words", not error and [line.split(":")[0] for line in text.splitlines()] == ["conflict-rule", "offline-first"], text)
        error, text = await call("search_notes", words="kubernetes")
        check("a search without a result is an answer, not an error", not error and "note" in text.lower(), text)
        error, text = await call("read_note", name="offline-first")
        check("read_note returns the complete note", not error and "Room" in text, text)
        for bad in ("../secret", "/etc/passwd", "no-such-note"):
            error, text = await call("read_note", name=bad)
            check(f"read_note refuses {bad} and says why", error and ("hyphens" in text or "There is no note" in text), text)
        if not args.url:
            error, text = await call("add_note", name="dark-mode", text="# Idea: dark mode\n")
            check("add_note saves a file", not error and (folder / "dark-mode.md").exists(), text)
            error, text = await call("add_note", name="offline-first", text="overwritten")
            check("add_note never replaces a note, and says why", error and "exists" in text and "Room" in (folder / "offline-first.md").read_text(), text)
            error, text = await call("add_note", name="../outside", text="x")
            check("add_note refuses a path", error and "hyphens" in text and not (folder.parent / "outside.md").exists(), text)
        index = (await client.read_resource("notes://index")).contents[0].text
        check("the resource lists the notes", "conflict-rule" in index, index)
        prompt = (await client.get_prompt("review", {"name": "offline-first"})).messages[0].content.text
        check("the prompt contains the name", "offline-first" in prompt, prompt)
    shutil.rmtree(folder.parent)
    print("All checks pass." if not failed else f"{failed} checks failed.")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(asyncio.run(main()))
