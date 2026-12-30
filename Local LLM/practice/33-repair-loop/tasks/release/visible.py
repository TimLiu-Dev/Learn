"""The loop runs these after every round. The model sees the failures, but it cannot change this file."""
from code_under_test import next_version

CASES = [
    # version, commits, expected, rule
    ("1.4.2", ["fix: crash on start"], "1.4.3", "a fix raises the patch number"),
    ("1.4.2", ["feat: dark mode"], "1.5.0", "a feature raises the minor number and sets patch to 0"),
    ("1.4.2", ["fix: a", "fix: b"], "1.4.3", "one release raises the number once, not once for each commit"),
    ("1.4.2", ["fix: a", "feat: b", "fix: c"], "1.5.0", "the biggest change decides"),
    ("1.4.2", ["feat!: new login"], "2.0.0", "an exclamation mark is a breaking change"),
    ("0.4.2", ["feat!: new login"], "0.5.0", "before 1.0.0, a breaking change raises only the minor number"),
    ("1.4.2", ["docs: readme"], "1.4.2", "documentation alone makes no release"),
    ("1.4.2", ["feat(ui): tabs"], "1.5.0", "a commit type can have a scope in brackets"),
]


def failures():
    found = []
    for version, commits, expected, rule in CASES:
        try:
            got = next_version(version, commits)
        except Exception as error:
            got = f"{type(error).__name__}: {error}"
        if got != expected:
            found.append(f"next_version({version!r}, {commits!r}): expected {expected!r}, got {got!r}. Rule: {rule}.")
    return found
