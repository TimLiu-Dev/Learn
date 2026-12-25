"""Milestone 2: the reading tools of Micro-Coder for every MCP client.

  python mcp_server.py path/to/project        speaks MCP on stdin and stdout, so it prints nothing itself

For Claude Code:  claude mcp add project-search -- "$PWD/../../.venv/bin/python" "$PWD/mcp_server.py" /path/to/project
"""

import sys
from pathlib import Path

import base  # noqa: F401  (finds Micro-Coder)
from mcp.server import MCPServer
from mcp.server.mcpserver.exceptions import ToolError
from microcoder import tools
from microcoder.policy import Policy, decide


def build_server(root: Path) -> MCPServer:
    """A server with exactly three tools: list_files(), search(pattern) and read_file(path, start=1, limit=200).

    - Each one asks decide(Policy(), name, arguments) first. Your rules count for a foreign client too: it must not read .env.
      (search and list_files already leave out such files: see Workspace.files in Micro-Coder.)
    - The docstring of each function becomes the description that the model sees. Say what the tool returns.
    - Raise the ToolError of the MCP package (imported above) for a refusal, and for a tools.ToolError of Micro-Coder.
      For every other exception the package hides the text, and then the model cannot correct its mistake.
    """
    # TODO: build_server
    raise NotImplementedError("build_server")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    build_server(Path(sys.argv[1])).run()
