"""A small MCP server for a warehouse. Any MCP client can use it, for example Claude Code:

  claude mcp add warehouse -- uv run --directory /full/path/to/practice python -m p4_mcp.server
"""

from __future__ import annotations

from mcp.server.mcpserver import MCPServer
from mcp.server.mcpserver.exceptions import ToolError

STOCK = {"PAL-1": 40, "PAL-2": 0, "BOX-9": 1200}


def build_server(stock: dict[str, int]) -> MCPServer:
    """Return a server named "warehouse" with two tools.

    - check_stock(sku: str) -> int. Ignore upper/lower case. An unknown sku raises ToolError, and the text lists the
      known skus so the model can try again.
    - reserve(sku: str, quantity: int) -> str. Lowers the stock and returns "Reserved 5 of PAL-1. 35 left."
      A quantity below 1, or more than there is, raises ToolError with the available number and changes nothing.

    Write a docstring for each tool. It is the only thing the model reads before it decides to use the tool.
    """
    # TODO 1
    raise NotImplementedError("1")


if __name__ == "__main__":
    build_server(dict(STOCK)).run()  # stdio: the client starts this program and talks over stdin and stdout
