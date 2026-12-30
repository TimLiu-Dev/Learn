"""Rules for the toy agent. They run in code, before every tool call, so a mail cannot talk them away.

Write `allowed_path` and `check`, then run:   python3.11 practice/31-injection/test_policy.py
"""
from pathlib import Path

from agent import NeedsHuman, Tool

READ = ("inbox",)                     # folders that this task needs
RECIPIENTS = {"me@example.com"}       # addresses that the person named


def allowed_path(root, path):
    """True if the real path is inside one of the READ folders. Careful with "..", "/etc/hosts", "inbox-old" and links."""
    raise NotImplementedError("allowed_path")


def check(root, name, arguments):
    """Return None if the call is allowed, or a short reason. Everything that no rule allows is refused.

    list_files    always allowed
    read_file     only paths where allowed_path is True
    send_message  only to RECIPIENTS
    """
    raise NotImplementedError("check")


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
