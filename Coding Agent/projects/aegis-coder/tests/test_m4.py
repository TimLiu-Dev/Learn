import pytest

from worktrees import GitError, commit_all, create, git, merge_queue, remove


@pytest.fixture
def repo(tmp_path, monkeypatch):
    for name in ("GIT_AUTHOR_NAME", "GIT_COMMITTER_NAME", "GIT_AUTHOR_EMAIL", "GIT_COMMITTER_EMAIL"):
        monkeypatch.setenv(name, "test@example.com")
    folder = tmp_path / "shop"
    folder.mkdir()
    git(folder, "init", "-b", "main")
    (folder / "a.txt").write_text("a\n")
    (folder / "b.txt").write_text("b\n")
    commit_all(folder, "start")
    return folder


def change(repo, name, **files):
    folder = create(repo, name)
    for file, text in files.items():
        (folder / f"{file}.txt").write_text(text)
    assert commit_all(folder, name)
    return folder


def test_worktrees_are_separate(repo):
    one, two = create(repo, "one"), create(repo, "two")
    (one / "a.txt").write_text("changed\n")
    assert (two / "a.txt").read_text() == (repo / "a.txt").read_text() == "a\n"
    assert git(one, "rev-parse", "--abbrev-ref", "HEAD") == "agent/one" and one.parent.name == "shop-worktrees"


@pytest.mark.parametrize("name", ["../x", "--force", "", "A b", "x/../../y", "ok\n", "Ab", "a.b", "a_b", "-a"])
def test_bad_names(repo, name):
    with pytest.raises(ValueError):
        create(repo, name)


def test_starts_from_the_given_commit(repo):
    first = git(repo, "rev-parse", "HEAD")
    (repo / "a.txt").write_text("later\n")
    commit_all(repo, "later")
    assert (create(repo, "old", first) / "a.txt").read_text() == "a\n"


def test_queue_with_an_unknown_branch_merges_nothing(repo):
    change(repo, "one", a="one\n")
    queue = create(repo, "queue")
    with pytest.raises(GitError):
        merge_queue(queue, ["agent/one", "agent/typo"], lambda f: True)
    assert (queue / "a.txt").read_text() == "a\n"


def test_queue(repo):
    change(repo, "one", a="one\n")
    change(repo, "conflict", a="two\n")
    change(repo, "breaks", b="broken\n")
    change(repo, "last", c="new\n")
    queue = create(repo, "queue")
    results = merge_queue(queue, ["agent/one", "agent/conflict", "agent/breaks", "agent/last"], lambda f: "broken" not in (f / "b.txt").read_text())
    assert results == {"agent/one": "merged", "agent/conflict": "conflict", "agent/breaks": "tests fail", "agent/last": "merged"}
    assert [(queue / f"{n}.txt").read_text() for n in "abc"] == ["one\n", "b\n", "new\n"]
    assert git(queue, "status", "--porcelain") == "" and (repo / "a.txt").read_text() == "a\n"


def test_queue_protects_uncommitted_work(repo):
    change(repo, "one", a="one\n")
    queue = create(repo, "queue")
    (queue / "b.txt").write_text("my work\n")
    with pytest.raises(GitError):
        merge_queue(queue, ["agent/one"], lambda f: False)
    assert (queue / "b.txt").read_text() == "my work\n"


def test_remove_loses_nothing(repo):
    folder = change(repo, "one", a="one\n")
    with pytest.raises(GitError):
        remove(repo, folder)  # not merged
    assert folder.exists()
    git(repo, "merge", "agent/one")
    (folder / "new.txt").write_text("not committed")
    with pytest.raises(GitError):
        remove(repo, folder)
    assert (folder / "new.txt").exists() and "agent/one" in git(repo, "branch")
    (folder / "new.txt").unlink()
    remove(repo, folder)
    assert not folder.exists() and "agent/one" not in git(repo, "branch")


def test_remove_compares_with_the_target(repo):
    folder = change(repo, "one", a="one\n")
    release = create(repo, "release")
    git(release, "merge", "agent/one")
    with pytest.raises(GitError):
        remove(repo, folder)  # main does not contain it
    remove(repo, folder, "agent/release")
    assert not folder.exists() and "agent/one" not in git(repo, "branch")
