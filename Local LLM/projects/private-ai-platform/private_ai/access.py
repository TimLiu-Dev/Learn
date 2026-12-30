"""Who may read what. This is the only place that decides it: search and agent team both ask here."""
import shutil
from pathlib import Path

from .parts.docsearch import readers

RULES = "access.json"


def rules(folder, names):
    """Set of (document, user) from access.json, for these documents. The user "*" means everybody.

    No access.json: nobody may read anything. A lost file must close the door, not open it.
    Some names are never documents, also if a rule fits: the rules file itself, hidden files, and links.
    A link can lead outside, or to a document with other rights."""
    raise NotImplementedError("rules")  # milestone 1


def allowed(folder, user):
    """Set of names of all documents that this user may read now."""
    raise NotImplementedError("allowed")  # milestone 1


def copy_for(user, folder, to):
    """A folder with copies of exactly the documents that this user may read. Agents that work there cannot find more.

    If `to` exists, it is complete and stays as it is: a job sees the same documents before and after a crash."""
    raise NotImplementedError("copy_for")  # milestone 4
