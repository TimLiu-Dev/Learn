"""Reads team.toml. Finished, nothing to do here."""
import tomllib
from dataclasses import dataclass
from pathlib import Path

from .pool import Pool, Server


@dataclass
class Config:
    docs: Path
    output: Path
    runs: Path
    workers: int
    rounds: int
    tokens: int
    seconds: float
    turns: int
    reply_tokens: int
    request: dict
    servers: list

    def chat(self):
        """The function that talks to the model servers."""
        return Pool([Server(**s) for s in self.servers], rest=2).chat


def load(path):
    path = Path(path).resolve()
    data = tomllib.loads(path.read_text())
    folders = {name: path.parent / data[name] for name in ("docs", "output", "runs")}
    return Config(**folders, workers=data["workers"], rounds=data["rounds"], **data["limits"], request=data.get("request", {}), servers=data["server"])
