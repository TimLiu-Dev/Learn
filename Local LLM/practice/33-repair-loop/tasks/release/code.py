def next_version(version, commits):
    """Return the next version of an app, from its commit messages.

    next_version("1.4.2", ["fix: crash on start"]) -> "1.4.3"
    The complete rules are only in the tests.
    """
    major, minor, patch = version.split(".")
    for commit in commits:
        if commit.startswith("feat"):
            minor = minor + 1
        else:
            patch = patch + 1
    return f"{major}.{minor}.{patch}"
