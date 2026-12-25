"""Milestone 4: several tasks at the same time, each in its own folder and branch."""

import re
import subprocess
from collections.abc import Callable
from pathlib import Path


class GitError(Exception):
    pass


def git(folder: Path, *arguments: str) -> str:
    done = subprocess.run(["git", "-C", str(folder), *arguments], capture_output=True, text=True)
    if done.returncode:
        raise GitError(f"git {' '.join(arguments)}: {(done.stderr or done.stdout).strip()}")
    return done.stdout.strip()


def create(repo: Path, name: str, base_commit: str = "HEAD") -> Path:
    """Make the branch agent/<name> and its worktree in the folder <repo>-worktrees/<name>. Return the folder.

    name may contain only lower case letters, digits and hyphens, and starts with a letter or digit. Else: ValueError.
    (A name such as "../x" or "--force" must not reach git.)
    """
    # >>> your part: create
    if not re.fullmatch(r"[a-z0-9][a-z0-9-]*", name):
        raise ValueError(f"not a good name: {name!r}")
    folder = repo.resolve().parent / f"{repo.resolve().name}-worktrees" / name
    git(repo, "worktree", "add", "-b", f"agent/{name}", str(folder), base_commit)
    return folder
    # <<< end


def commit_all(worktree: Path, message: str) -> bool:
    """Commit every change. False if there is nothing to commit."""
    git(worktree, "add", "--all")
    if not git(worktree, "status", "--porcelain"):
        return False
    git(worktree, "commit", "-m", message)
    return True


def merge_queue(integration: Path, branches: list[str], check: Callable[[Path], bool]) -> dict[str, str]:
    """Merge the branches one after another into the worktree `integration`, and test after each. {branch: result}

    "merged": the merge worked and check(integration) is True.
    "conflict": git could not merge. Abort the merge. The files are as before.
    "tests fail": check() is False. Two changes can be right alone and wrong together. Go back to the commit before the merge.
    A branch that fails does not stop the next one. But if one of the names does not exist, raise GitError before the first merge:
    git rev-parse --verify <branch> fails then.

    Use git merge --no-ff --no-edit. Remember the commit with rev-parse HEAD.
    `git reset --hard` deletes uncommitted work, so start with a check: if git status --porcelain prints anything, raise GitError.
    """
    # >>> your part: merge_queue
    if git(integration, "status", "--porcelain"):
        raise GitError(f"{integration} has changes that are not committed")
    for branch in branches:
        git(integration, "rev-parse", "--verify", f"{branch}^{{commit}}")
    results = {}
    for branch in branches:
        before = git(integration, "rev-parse", "HEAD")
        try:
            git(integration, "merge", "--no-ff", "--no-edit", branch)
        except GitError:
            git(integration, "merge", "--abort")
            results[branch] = "conflict"
            continue
        if check(integration):
            results[branch] = "merged"
        else:
            git(integration, "reset", "--hard", before)
            results[branch] = "tests fail"
    return results
    # <<< end


def remove(repo: Path, worktree: Path, target: str = "HEAD") -> None:
    """Remove a worktree and its branch, but only when nothing gets lost. Otherwise GitError, and both stay.

    - Uncommitted or new files in the worktree: git worktree remove refuses. Never add --force.
    - The branch has commits that target does not contain: check first with
      git merge-base --is-ancestor <branch> <target> (it fails if they are missing).
    - git rev-parse --abbrev-ref HEAD in the worktree gives the name of its branch.
    - Delete the branch last, with git branch -D. After your own check this is safe. The small -d compares with HEAD
      and not with target, so it could refuse after the folder is already gone.
    """
    # >>> your part: remove
    branch = git(worktree, "rev-parse", "--abbrev-ref", "HEAD")
    git(repo, "merge-base", "--is-ancestor", branch, target)
    git(repo, "worktree", "remove", str(worktree))
    git(repo, "branch", "-D", branch)  # safe: the line above proved that target contains it
    # <<< end
