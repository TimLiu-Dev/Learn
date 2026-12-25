"""Milestone 1: a short map of a project for the start of the context.

  python repo_map.py path/to/project [word from the task ...]
"""

import re
import sys
from collections import Counter
from dataclasses import dataclass, field
from pathlib import Path

import tree_sitter_kotlin
import tree_sitter_python
from tree_sitter import Language, Parser, Query, QueryCursor

SKIP = {".git", ".venv", "__pycache__", "node_modules", "build", ".gradle"}
LANGUAGES = {
    ".py": (Language(tree_sitter_python.language()), """
        (class_definition name: (identifier) @name) @definition
        (function_definition name: (identifier) @name) @definition"""),
    ".kt": (Language(tree_sitter_kotlin.language()), """
        (class_declaration name: (identifier) @name) @definition
        (object_declaration name: (identifier) @name) @definition
        (function_declaration name: (identifier) @name) @definition"""),
}


@dataclass
class File:
    path: str
    definitions: list[tuple[str, int, str]] = field(default_factory=list)  # (name, line, first line of the code)
    names: Counter = field(default_factory=Counter)  # how often each identifier occurs, without its own definitions


def parse(path: str, source: str) -> File:
    language, query = LANGUAGES[Path(path).suffix]
    tree = Parser(language).parse(source.encode())
    lines, result = source.splitlines(), File(path)
    for _, match in QueryCursor(Query(language, query)).matches(tree.root_node):
        name, node = match["name"][0], match["definition"][0]
        row = name.start_point[0]
        result.definitions.append((name.text.decode(), row + 1, lines[row].strip()))
    result.definitions.sort(key=lambda d: d[1])
    result.names = Counter(re.findall(r"[^\W\d]\w*", source))
    result.names.subtract(name for name, _, _ in result.definitions)
    return result


def parse_project(root: Path) -> list[File]:
    paths = sorted(p for p in root.rglob("*") if p.suffix in LANGUAGES and not SKIP & set(p.relative_to(root).parts))
    return [parse(str(p.relative_to(root)), p.read_text(encoding="utf-8", errors="replace")) for p in paths]


def links(files: list[File]) -> dict[str, dict[str, float]]:
    """{file: {file that it uses: weight}}. The nodes are files, not functions.

    File A uses file B when a name that B defines occurs in A (A.names, count above 0). The weight is the sum of
    count ** 0.5 for these names: the square root stops one very frequent name from deciding everything.
    A name that several files define, such as "get" or "main", says little. Divide by the number of files that define it.
    A file has no link to itself. Every file is a key, also one that uses nothing.
    """
    # TODO: links
    raise NotImplementedError("links")


def rank(graph: dict[str, dict[str, float]], start: dict[str, float] | None = None, damping: float = 0.85, rounds: int = 50) -> dict[str, float]:
    """PageRank. A file is important when important files use it. All values together are 1.

    start: weights of files that the task names. They get the "random jump". Without start, all files are equal.
           Names in start that are not in the graph are ignored. If nothing is left, or only zeros, it is the same as without start.
    In each round: new[f] = (1 - damping) * jump[f] + damping * (what the users of f give).
    A file gives its value to the files that it uses, in proportion to the weights.
    A file that uses nothing gives its value to all files, in proportion to jump. Otherwise value gets lost.
    An empty graph gives {}.
    """
    # TODO: rank
    raise NotImplementedError("rank")


def tokens(text: str) -> int:
    """A rough estimate for code. For exact numbers ask the provider (lesson 0003)."""
    return -(-len(text) // 3)


def draw(files: list[File], values: dict[str, float], budget: int = 1000) -> str:
    """The map: the most important file first (equal values: by path), each followed by its definitions:

    shop/cart.py
      12: def total(items, coupon=0):

    Add whole lines while tokens(map) <= budget. Stop at the first line that does not fit.
    (The lab went on and tried smaller files. Here the most important files come first, and the map simply ends.)
    Do not end with a file name that has no definition below it. Leave out files without definitions.
    No line break at the end.
    """
    # TODO: draw
    raise NotImplementedError("draw")


def repo_map(root: Path, task: str = "", budget: int = 1000) -> str:
    """Files count more when the task contains their name or a name that they define."""
    files, words = parse_project(Path(root)), set(re.findall(r"\w+", task))
    start = {f.path: len(words & ({Path(f.path).stem} | {d[0] for d in f.definitions})) for f in files}
    return draw(files, rank(links(files), start), budget)


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    print(repo_map(Path(sys.argv[1]), " ".join(sys.argv[2:])))
