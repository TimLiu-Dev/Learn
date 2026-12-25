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
    # >>> your part: build_server
    server, workspace = MCPServer("project-search"), tools.Workspace(root)

    def run(name: str, **arguments) -> str:
        verdict, reason = decide(Policy(), name, arguments)
        if verdict != "allow":
            raise ToolError(f"Not allowed: {reason}")
        try:
            return getattr(tools, name)(workspace, **arguments)
        except tools.ToolError as error:
            raise ToolError(str(error)) from None

    @server.tool()
    def list_files() -> str:
        """List the files of the project, one path per line."""
        return run("list_files")

    @server.tool()
    def search(pattern: str) -> str:
        """Find a regular expression in all text files. Returns path:line: text, at most 50 matches."""
        return run("search", pattern=pattern)

    @server.tool()
    def read_file(path: str, start: int = 1, limit: int = 200) -> str:
        """Read a part of a file. Returns the lines with their numbers, and says how to continue."""
        return run("read_file", path=path, start=start, limit=limit)

    return server
    # <<< end


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    build_server(Path(sys.argv[1])).run()
