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
    folder = Path(folder).resolve()
    if not (folder / RULES).is_file():
        return set()
    real = {name for name in names if name != RULES and not any(part.startswith(".") for part in Path(name).parts)
            and (folder / name).resolve() == folder / name}  # a link would have another path here
    return set(readers(folder, real))


def allowed(folder, user):
    """Set of names of all documents that this user may read now."""
    names = {path.relative_to(folder).as_posix() for path in Path(folder).rglob("*") if path.is_file()}
    return {name for name, reader in rules(folder, names) if reader in ("*", user)}


def copy_for(user, folder, to):
    """A folder with copies of exactly the documents that this user may read. Agents that work there cannot find more.

    If `to` exists, it is complete and stays as it is: a job sees the same documents before and after a crash."""
    if not to.exists():
        draft = to.with_name(to.name + ".draft")  # a crash in the middle leaves only a draft
        shutil.rmtree(draft, ignore_errors=True)
        draft.mkdir(parents=True)
        for name in allowed(folder, user):
            (draft / name).parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(Path(folder) / name, draft / name)
        draft.rename(to)
    return to
