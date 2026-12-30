"""Reads platform.toml. Finished, nothing to do here."""
import tomllib
from dataclasses import dataclass
from pathlib import Path


@dataclass
class Config:
    address: str        # the gateway, as the other parts of the platform see it
    documents: Path     # with access.json in it
    data: Path          # jobs, search index, traces, private reports. Never public
    published: Path     # approved reports
    open_jobs: int      # for each user
    embeddings: dict
    team: dict
    raw: dict           # the complete file. The gateway reads its own sections


def load(path):
    path = Path(path).resolve()
    raw = tomllib.loads(path.read_text(encoding="utf-8"))
    settings = dict(raw["platform"])
    for name in ("documents", "data", "published"):
        settings[name] = path.parent / settings[name]
    settings["data"].mkdir(parents=True, exist_ok=True)
    return Config(**settings, embeddings=raw["embeddings"], team=raw["team"], raw=raw)
