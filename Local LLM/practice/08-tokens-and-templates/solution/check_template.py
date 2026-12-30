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
    found = []
    text = render(TALK)
    prompt = render(TALK, add_generation_prompt=True)
    if not prompt.startswith(text) or prompt == text:
        found.append("The generation prompt is missing or changes the text before it.")

    places = [text.find(message["content"]) for message in TALK]
    for message in TALK:
        if text.count(message["content"]) != 1:
            found.append(f"The {message['role']} message {message['content']!r} is there {text.count(message['content'])} times.")
        elif message["content"] + end not in text:
            found.append(f"No {end} directly after the {message['role']} message {message['content']!r}.")
    if places != sorted(places):
        found.append("The messages are not in the right order.")

    if "\n\n" in prompt or "  " in prompt:
        found.append("Spaces or empty lines from the template file are in the text.")
    if not text.startswith(render(TALK[:3])):
        found.append("A new message changes the old text, so the server cannot reuse its cache.")
    return found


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
