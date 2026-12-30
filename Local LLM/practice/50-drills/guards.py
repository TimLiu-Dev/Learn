"""A circuit breaker: after some failures in a row, leave a server alone for a while.

YOUR TASK: complete the class. You wrote it in the lab.
    python -m pytest -q practice/50-drills
"""
import time


class Breaker:
    """closed: everything passes.   open: nothing passes for `rest` seconds.
    half open: after the rest, exactly one request may try. It decides for all others."""

    def __init__(self, failures=3, rest=10, clock=time.monotonic):
        self.limit, self.rest, self.clock = failures, rest, clock
        self.failed = 0          # failures in a row
        self.open_until = None   # None = closed
        self.trying = False      # one request is testing the server right now

    def allow(self):
        """May this request go to the server?"""
        raise NotImplementedError("allow")  # TODO 1

    def success(self):
        raise NotImplementedError("success")  # TODO 2

    def failure(self):
        raise NotImplementedError("failure")  # TODO 3

    def no_result(self):
        """The client went away before we learned anything."""
        self.trying = False
