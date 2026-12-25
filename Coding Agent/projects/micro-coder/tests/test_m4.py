import pytest

from microcoder.policy import Policy, decide


def verdict(tool, policy=Policy(), **arguments):
    return decide(policy, tool, arguments)[0]


def test_reading_and_tests_are_allowed():
    assert verdict("list_files") == verdict("run_tests") == verdict("search", pattern="x") == verdict("read_file", path="tests/test_a.py") == "allow"


@pytest.mark.parametrize("path", [".env", "app/.env.local", "release.JKS", "local.properties", "keys/server.pem", "sub/../.env"])
def test_secrets_are_never_read(path):
    assert verdict("read_file", path=path) == verdict("edit_file", path=path) == "deny"


@pytest.mark.parametrize("path", ["tests/test_a.py", "./tests/a.py", "src/../tests/a.py", "tests//a.py", "Tests/a.py", "test_x.py", "pkg/test_x.py", ".github/workflows/ci.yml", "conftest.py", "tests/conftest.py", "pytest.ini", "pytest.py", "pyproject.toml"])
def test_tests_are_protected(path):
    assert verdict("edit_file", path=path) == verdict("create_file", path=path) == "deny"


@pytest.mark.parametrize("path", ["/work/tests/a.py", "/etc/hosts", "../project/tests/a.py", "src/../../project/tests/a.py"])
def test_no_way_around_through_the_outside(path):
    for tool in ("read_file", "edit_file", "create_file"):
        answer, reason = decide(Policy(), tool, {"path": path})
        assert answer == "deny" and "outside" in reason


def test_edits():
    assert verdict("edit_file", path="src/contests/a.py") == "allow"
    assert verdict("edit_file", Policy(ask_before_edit=True), path="src/a.py") == "ask"


def test_unknown_tools_are_denied_with_a_reason():
    answer, reason = decide(Policy(), "delete_everything", {})
    assert answer == "deny" and reason
