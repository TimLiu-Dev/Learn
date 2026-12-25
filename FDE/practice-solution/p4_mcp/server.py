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
    # >>> your part: 1
    server = MCPServer("warehouse")

    def known(sku: str) -> str:
        if sku.upper() not in stock:
            raise ToolError(f"Unknown sku {sku}. Known: {', '.join(sorted(stock))}")
        return sku.upper()

    @server.tool()
    def check_stock(sku: str) -> int:
        """Return how many pieces of one product (sku, for example PAL-1) are in the warehouse."""
        return stock[known(sku)]

    @server.tool()
    def reserve(sku: str, quantity: int) -> str:
        """Reserve pieces of one product for an order. This lowers the stock. Check the stock first."""
        sku = known(sku)
        if not 1 <= quantity <= stock[sku]:
            raise ToolError(f"Cannot reserve {quantity} of {sku}. Available: {stock[sku]}")
        stock[sku] -= quantity
        return f"Reserved {quantity} of {sku}. {stock[sku]} left."

    return server
    # <<< end


if __name__ == "__main__":
    build_server(dict(STOCK)).run()  # stdio: the client starts this program and talks over stdin and stdout
