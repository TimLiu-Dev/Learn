"""Your documents as a tool for any harness that speaks MCP, with the rights of one person.

    pip install mcp==2.4.1
    PLATFORM_KEY=sk-... python tools/mcp_server.py        the harness starts it, over stdin and stdout

It holds no rights and no documents. It only asks the running platform with the key of the person,
so /api/ask decides who may read what, and the limits and the log work as for the page.
"""
import os

import httpx
from mcp.server import MCPServer
from mcp.server.mcpserver.exceptions import ToolError

ADDRESS = os.environ.get("PLATFORM_ADDRESS", "http://127.0.0.1:9000")
KEY = os.environ["PLATFORM_KEY"]  # from the settings of the harness. Never an argument of the tool: the model would see it

server = MCPServer("company-documents", instructions="Answers from internal company documents, with sources.")


@server.tool()
def ask_documents(question: str) -> str:
    """Ask one complete question about internal documents: services, decisions, incidents, meetings. Read only."""
    try:
        reply = httpx.post(f"{ADDRESS}/api/ask", json={"question": question}, headers={"Authorization": f"Bearer {KEY}"}, timeout=300, trust_env=False)
        data = reply.json()
    except (httpx.HTTPError, ValueError) as error:
        raise ToolError(f"The platform did not answer: {type(error).__name__}") from None
    if reply.status_code != 200:
        raise ToolError(f"The platform refused the question with status {reply.status_code}.")
    if not data["found"]:
        return "Not found in the documents that this person may read."
    lines = [data["answer"], *(f"Source {s['id']}: {s['quote']}" for s in data["sources"]), *(f"Warning: {p}" for p in data["problems"])]
    return "\n".join(lines)


if __name__ == "__main__":
    server.run()  # stdio: never print() here, the output belongs to the protocol
