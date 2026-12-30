import pytest
from agent_team.config import load
from fake_server import FakeServer


@pytest.fixture
def fake():
    server = FakeServer()
    yield server
    server.close()


@pytest.fixture
def folder(tmp_path, fake):
    """A small project: three documents, a secret next to them, and a team.toml that points to the fake server."""
    docs = tmp_path / "docs"
    (docs / "sub").mkdir(parents=True)
    for name, text in {"a.md": "Alpha was born in 1990.\nIt likes tea.", "b.md": "Beta costs 5 euros.", "c.md": "Gamma is blue.", "sub/d.md": "Delta login timeout is 30.", ".env": "KEY=1"}.items():
        (docs / name).write_text(text)
    (tmp_path / "secret.txt").write_text("top secret")
    (docs / "link.md").symlink_to(tmp_path / "secret.txt")
    (tmp_path / "team.toml").write_text(f"""
docs = "docs"
output = "output"
runs = "runs"
workers = 4
rounds = 2
[limits]
tokens = 10_000
seconds = 60
turns = 6
reply_tokens = 500
[[server]]
name = "fake"
base = "{fake.base}"
model = "fake"
""")
    return tmp_path


@pytest.fixture
def config(folder):
    return load(folder / "team.toml")
