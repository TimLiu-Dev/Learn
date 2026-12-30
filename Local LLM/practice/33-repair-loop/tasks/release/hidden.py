"""The same rules with other values. The loop runs this once, at the end, and the model never sees it.
A program that only learned the visible answers by heart fails here."""
from code_under_test import next_version

CASES = [
    ("2.9.9", ["fix: x"], "2.9.10"),
    ("3.0.7", ["docs: x", "feat: y"], "3.1.0"),
    ("0.9.1", ["fix!: y"], "0.10.0"),
    ("4.1.0", ["fix(api)!: y"], "5.0.0"),
    ("4.1.3", [], "4.1.3"),
    ("4.1.3", ["fix: features are slow"], "4.1.4"),
]


def failures():
    found = []
    for version, commits, expected in CASES:
        try:
            got = next_version(version, commits)
        except Exception as error:
            got = f"{type(error).__name__}: {error}"
        if got != expected:
            found.append(f"next_version({version!r}, {commits!r}): expected {expected!r}, got {got!r}.")
    return found
