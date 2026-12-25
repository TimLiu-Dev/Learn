"""The model that the whole course uses. Settings come from the .env file in the course folder."""

import os
from pathlib import Path

import anthropic


def load_env() -> None:
    """Read the nearest .env file. A variable that is already set wins."""
    for folder in Path(__file__).resolve().parents:
        file = folder / ".env"
        if file.exists():
            for line in file.read_text().splitlines():
                name, found, value = line.partition("=")
                if found and not name.lstrip().startswith("#"):
                    os.environ.setdefault(name.strip(), value.strip())
            return


load_env()
MODEL = os.environ.get("COURSE_MODEL") or "claude-opus-5-6"
client = anthropic.Anthropic(
    base_url=os.environ.get("COURSE_BASE_URL") or None,
    api_key=os.environ.get("COURSE_API_KEY") or None,  # None: the SDK looks for its own sign-in
    timeout=300,
)


def text_of(response) -> str:
    """The visible text of an answer. Other blocks, such as thinking, are skipped."""
    return "".join(block.text for block in response.content if block.type == "text")
