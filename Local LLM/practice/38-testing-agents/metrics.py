"""Numbers from repeated runs. A run is a dict: task, right, tokens, steps, reason."""


def by_task(runs):
    """Return a dict: task -> list of its runs, in the same order."""
    raise NotImplementedError("by_task")


def pass_all(runs, k):
    """pass^k: the chance that k runs of the same task are all right, as an average over the tasks.

    For one task with n runs, c of them right: comb(c, k) / comb(n, k), with comb from the module math.
    """
    raise NotImplementedError("pass_all")


def label(group):
    """stable: every run is right. broken: no run is right. flaky: everything between."""
    raise NotImplementedError("label")


def tokens_per_solved(runs):
    """All tokens, also those of failed runs, divided by the number of right runs. float("inf") if nothing is right."""
    raise NotImplementedError("tokens_per_solved")


def regressions(old, new):
    """Sorted names of tasks that were stable before and are not stable now. A missing task counts too."""
    raise NotImplementedError("regressions")
