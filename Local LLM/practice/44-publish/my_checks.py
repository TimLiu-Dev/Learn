"""Your part: check a model folder before you publish it. Test it with: python test_my_checks.py"""
import json
import re
from pathlib import Path

NEEDED = ["license", "base_model", "base_model_revision", "language"]
ALLOWED = {"config.json", "generation_config.json", "tokenizer.json", "tokenizer_config.json", "chat_template.jinja",
           "model.safetensors.index.json", "README.md", "LICENSE"}


def front_matter(text):
    """Read the simple `key: value` lines between the first two lines `---` of a README.md. Return a dict of texts."""
    raise NotImplementedError("front_matter")


def score_rows(text):
    """Find table rows like `| tuned | 88 | 100 |`. Return {"tuned": (88, 100)}. Ignore all other rows."""
    raise NotImplementedError("score_rows")


def problems(folder, results):
    """Return a list of short sentences, one for each problem. An empty list means: ready.

    folder: the model folder, with README.md
    results: folder with NAME.jsonl files. Every row has "right": true or false.

    1. One of the NEEDED keys is missing in the front matter.
    2. base_model_revision is not a full commit id: 40 characters, 0-9 and a-f.
    3. A row of the score table has no results file, or the numbers are different.
    4. There is no score row at all.
    5. A file is in the folder that is not in ALLOWED and does not end with .safetensors or .gguf.
    """
    raise NotImplementedError("problems")
