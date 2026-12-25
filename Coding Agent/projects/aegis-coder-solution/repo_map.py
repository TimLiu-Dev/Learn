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
    # >>> your part: links
    defined_in: dict[str, set[str]] = {}
    for file in files:
        for name, _, _ in file.definitions:
            defined_in.setdefault(name, set()).add(file.path)
    graph: dict[str, dict[str, float]] = {file.path: {} for file in files}
    for file in files:
        for name, count in file.names.items():
            if count <= 0:
                continue
            targets = defined_in.get(name, set())
            for target in targets - {file.path}:
                graph[file.path][target] = graph[file.path].get(target, 0) + count**0.5 / len(targets)
    return graph
    # <<< end


def rank(graph: dict[str, dict[str, float]], start: dict[str, float] | None = None, damping: float = 0.85, rounds: int = 50) -> dict[str, float]:
    """PageRank. A file is important when important files use it. All values together are 1.

    start: weights of files that the task names. They get the "random jump". Without start, all files are equal.
           Names in start that are not in the graph are ignored. If nothing is left, or only zeros, it is the same as without start.
    In each round: new[f] = (1 - damping) * jump[f] + damping * (what the users of f give).
    A file gives its value to the files that it uses, in proportion to the weights.
    A file that uses nothing gives its value to all files, in proportion to jump. Otherwise value gets lost.
    An empty graph gives {}.
    """
    # >>> your part: rank
    if not graph:
        return {}
    wanted = {f: (start or {}).get(f, 0) for f in graph}
    total = sum(wanted.values())
    jump = {f: wanted[f] / total if total else 1 / len(graph) for f in graph}
    value = dict(jump)
    for _ in range(rounds):
        lost = sum(value[f] for f in graph if not graph[f])
        new = {f: ((1 - damping) + damping * lost) * jump[f] for f in graph}
        for f, targets in graph.items():
            weight = sum(targets.values())
            for target, w in targets.items():
                new[target] += damping * value[f] * w / weight
        value = new
    return value
    # <<< end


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
    # >>> your part: draw
    result = ""
    for file in sorted(files, key=lambda f: (-values.get(f.path, 0), f.path)):
        block = file.path
        for _, line, code in file.definitions:
            longer = f"{block}\n  {line}: {code}"
            if tokens(f"{result}\n{longer}" if result else longer) > budget:
                if block != file.path:
                    result += ("\n" if result else "") + block
                return result
            block = longer
        if file.definitions:
            result += ("\n" if result else "") + block
    return result
    # <<< end


def repo_map(root: Path, task: str = "", budget: int = 1000) -> str:
    """Files count more when the task contains their name or a name that they define."""
    files, words = parse_project(Path(root)), set(re.findall(r"\w+", task))
    start = {f.path: len(words & ({Path(f.path).stem} | {d[0] for d in f.definitions})) for f in files}
    return draw(files, rank(links(files), start), budget)


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    print(repo_map(Path(sys.argv[1]), " ".join(sys.argv[2:])))
