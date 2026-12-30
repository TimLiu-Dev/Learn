"""Find errors in a chat template without a model.

    pip install -r requirements.txt
    python check_template.py                        checks every file in templates/
    python check_template.py PATH END_MARKER        checks another file, for example a chat_template.jinja
"""
import re
import sys
from pathlib import Path

from jinja2.sandbox import ImmutableSandboxedEnvironment

TALK = [
    {"role": "system", "content": "Answer with one word."},
    {"role": "user", "content": "Capital of Norway?"},
    {"role": "assistant", "content": "Oslo."},
    {"role": "user", "content": "And of Vietnam?"},
]


def load(path):
    """Return a function render(messages, add_generation_prompt) -> text. A template is code, so it runs in a sandbox."""
    environment = ImmutableSandboxedEnvironment(trim_blocks=True, lstrip_blocks=True)
    environment.globals["raise_exception"] = lambda message: (_ for _ in ()).throw(ValueError(message))
    source = Path(path).read_text()
    # Hugging Face adds the tag {% generation %} for training. Plain Jinja does not know it.
    source = re.sub(r"(\{%-?\s*)generation\b", r"\1if true", source)
    source = re.sub(r"(\{%-?\s*)endgeneration\b", r"\1endif", source)
    template = environment.from_string(source)
    return lambda messages, add_generation_prompt=False: template.render(messages=messages, add_generation_prompt=add_generation_prompt)


def problems(render, end):
    """Return a list of sentences, one for each error. An empty list means: nothing found.

    `end` is the text that closes a message, for example "<|im_end|>".
    """
    # TODO: write five checks with TALK.
    # 1. The generation prompt: with add_generation_prompt=True the text is longer, and it starts with the text without it.
    # 2. Every content is in the text exactly once, and in the right order.
    # 3. Every content is followed directly by `end`.
    # 4. No spaces from the template file: no empty line, and no two spaces together.
    # 5. Old text never changes: the text of the first 3 messages is the beginning of the text of all 4.
    raise NotImplementedError("problems")


if __name__ == "__main__":
    if len(sys.argv) == 3:
        files = [(Path(sys.argv[1]), sys.argv[2])]
    else:
        folder = Path(__file__).resolve().parent
        folder = folder.parent if folder.name == "solution" else folder
        files = [(path, "<end_of_turn>" if "turns" in path.name else "<|im_end|>") for path in sorted((folder / "templates").glob("*.jinja"))]
    for path, end in files:
        found = problems(load(path), end)
        print(f"{path.name}: {'ok' if not found else ''}")
        for sentence in found:
            print(f"    {sentence}")
