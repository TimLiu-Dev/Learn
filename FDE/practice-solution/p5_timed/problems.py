"""Three problems in the style of an FDE coding round. For each one: 30 minutes, no AI help, and speak aloud.

Before you type: repeat the problem in your own words, ask what is unclear, and name one odd input.
"""

from __future__ import annotations


def sessions(events: list[tuple[str, int]], gap: int) -> dict[str, list[tuple[int, int, int]]]:
    """Group user events into sessions.

    events are (user, second) in ANY order. A new session starts when more than `gap` seconds passed since the user's
    previous event. Return for each user a list of (first second, last second, number of events), oldest first.
    """
    # >>> your part: 1
    result: dict[str, list[tuple[int, int, int]]] = {}
    for user, second in sorted(events):
        mine = result.setdefault(user, [])
        if mine and second - mine[-1][1] <= gap:
            start, _, count = mine[-1]
            mine[-1] = (start, second, count + 1)
        else:
            mine.append((second, second, 1))
    return result
    # <<< end


def rollout_plan(depends_on: dict[str, list[str]]) -> list[list[str]]:
    """Plan a deployment in waves. depends_on["api"] = ["db"] means that db must be running before api.

    Everything in one wave can start at the same time. Put each service in the earliest possible wave, and sort the
    names inside a wave. A service may appear only as a dependency. Raise ValueError when there is a cycle.
    """
    # >>> your part: 2
    waiting = {name: set(needs) for name, needs in depends_on.items()}
    for needs in depends_on.values():
        for name in needs:
            waiting.setdefault(name, set())
    waves = []
    while waiting:
        ready = sorted(name for name, needs in waiting.items() if not needs)
        if not ready:
            raise ValueError("cycle: " + ", ".join(sorted(waiting)))
        waves.append(ready)
        for name in ready:
            del waiting[name]
        for needs in waiting.values():
            needs.difference_update(ready)
    return waves
    # <<< end


def reconcile(ours: list[dict], theirs: list[dict], tolerance_cents: int = 0) -> dict[str, list]:
    """Compare two exports of invoices: {"id": " INV-1 ", "cents": 500}.

    Ids are the same when they match without outer spaces and without upper/lower case. An id can appear several times
    in one export (partial invoices): add its cents. Return sorted lists:
    {"only_ours": [ids], "only_theirs": [ids], "different": [(id, our cents, their cents)]}, with ids in upper case.
    A difference up to tolerance_cents is not reported.
    """
    # >>> your part: 3
    def totals(rows: list[dict]) -> dict[str, int]:
        sums: dict[str, int] = {}
        for row in rows:
            key = row["id"].strip().upper()
            sums[key] = sums.get(key, 0) + row["cents"]
        return sums

    a, b = totals(ours), totals(theirs)
    return {
        "only_ours": sorted(a.keys() - b.keys()),
        "only_theirs": sorted(b.keys() - a.keys()),
        "different": sorted((key, a[key], b[key]) for key in a.keys() & b.keys() if abs(a[key] - b[key]) > tolerance_cents),
    }
    # <<< end
