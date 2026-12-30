"""Read the TOML file and turn it into a Config. Every mistake gets a message that says what to change."""
import tomllib
from dataclasses import dataclass, field
from pathlib import Path


class ConfigError(Exception):
    pass


@dataclass(frozen=True)
class Target:
    """One model on one server on one machine."""
    name: str
    base: str
    model: str
    machine: str
    runtime: str
    settings: str
    key_env: str = ""  # name of the environment variable that holds the API key, never the key itself
    options: dict = field(default_factory=dict)  # goes into every request


@dataclass(frozen=True)
class Plan:
    repeats: int = 3
    write_tokens: int = 200
    prompt_tokens: tuple = (100, 8000)
    parallel: tuple = (1, 2, 4)
    cases: str = ""
    case_repeats: int = 1
    run_code: bool = False
    timeout: int = 600


@dataclass(frozen=True)
class Config:
    plan: Plan
    targets: tuple
    folder: Path


def _build(kind, values, where):
    try:
        return kind(**{key: tuple(value) if isinstance(value, list) else value for key, value in values.items()})
    except TypeError as error:
        raise ConfigError(f"{where}: {str(error).split('__init__() ')[-1]}") from None


def load(path):
    path = Path(path)
    try:
        data = tomllib.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError:
        raise ConfigError(f"no file {path}. Copy localbench.example.toml first.") from None
    except tomllib.TOMLDecodeError as error:
        raise ConfigError(f"{path}: {error}") from None
    plan = _build(Plan, data.get("run", {}), "[run]")
    targets = tuple(_build(Target, values, f"[[target]] number {number}") for number, values in enumerate(data.get("target", []), 1))
    if not targets:
        raise ConfigError("the file needs at least one [[target]]")
    names = [target.name for target in targets]
    if len(set(names)) < len(names):
        raise ConfigError(f"every target needs its own name, but the names are {names}")
    if min((plan.repeats, plan.case_repeats, plan.write_tokens, *plan.prompt_tokens, *plan.parallel)) < 1:
        raise ConfigError("[run]: every number must be 1 or more")
    return Config(plan, targets, path.resolve().parent)
