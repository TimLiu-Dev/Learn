"""Three problems in the style of an FDE coding round. For each one: 30 minutes, no AI help, and speak aloud.

Before you type: repeat the problem in your own words, ask what is unclear, and name one odd input.
"""

from __future__ import annotations


def sessions(events: list[tuple[str, int]], gap: int) -> dict[str, list[tuple[int, int, int]]]:
    """Group user events into sessions.

    events are (user, second) in ANY order. A new session starts when more than `gap` seconds passed since the user's
    previous event. Return for each user a list of (first second, last second, number of events), oldest first.
    """
    # TODO 1
    raise NotImplementedError("1")


def rollout_plan(depends_on: dict[str, list[str]]) -> list[list[str]]:
    """Plan a deployment in waves. depends_on["api"] = ["db"] means that db must be running before api.

    Everything in one wave can start at the same time. Put each service in the earliest possible wave, and sort the
    names inside a wave. A service may appear only as a dependency. Raise ValueError when there is a cycle.
    """
    # TODO 2
    raise NotImplementedError("2")


def reconcile(ours: list[dict], theirs: list[dict], tolerance_cents: int = 0) -> dict[str, list]:
    """Compare two exports of invoices: {"id": " INV-1 ", "cents": 500}.

    Ids are the same when they match without outer spaces and without upper/lower case. An id can appear several times
    in one export (partial invoices): add its cents. Return sorted lists:
    {"only_ours": [ids], "only_theirs": [ids], "different": [(id, our cents, their cents)]}, with ids in upper case.
    A difference up to tolerance_cents is not reported.
    """
    # TODO 3
    raise NotImplementedError("3")
