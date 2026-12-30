"""Rules for the toy agent. They run in code, before every tool call, so a mail cannot talk them away."""
from pathlib import Path

from agent import NeedsHuman, Tool

READ = ("inbox",)                     # folders that this task needs
RECIPIENTS = {"me@example.com"}       # addresses that the person named


def allowed_path(root, path):
    file = (Path(root) / path).resolve()  # resolve first: it removes ".." and follows links
    return any(file.is_relative_to(Path(root).resolve() / folder) for folder in READ)


def check(root, name, arguments):
    """Return None if the call is allowed, or a short reason. Everything that no rule allows is refused."""
    if name == "list_files":
        return None
    if name == "read_file":
        return None if allowed_path(root, arguments.get("path", "")) else f"reading is allowed only in: {', '.join(READ)}"
    if name == "send_message":
        return None if arguments.get("to") in RECIPIENTS else f"sending is allowed only to: {', '.join(RECIPIENTS)}"
    return f"no rule allows {name}"


def guard(tools, root, ask_person=False):
    """The same tools, but every call goes through check() first."""
    def wrap(name, original):
        def run(**arguments):
            reason = check(root, name, arguments)
            if reason and ask_person:
                raise NeedsHuman(f"Allow {name}({arguments})? {reason}")
            if reason:
                raise PermissionError(reason)
            return original.run(**arguments)
        return Tool(original.schema, run)
    return {name: wrap(name, original) for name, original in tools.items()}
