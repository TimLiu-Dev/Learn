"""A circuit breaker: after some failures in a row, leave a server alone for a while."""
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
        if self.open_until is None:
            return True
        if self.trying or self.clock() < self.open_until:
            return False
        self.trying = True
        return True

    def success(self):
        self.failed, self.open_until, self.trying = 0, None, False

    def failure(self):
        self.failed += 1
        if self.trying or self.failed >= self.limit:
            self.open_until = self.clock() + self.rest
        self.trying = False

    def no_result(self):
        """The client went away before we learned anything."""
        self.trying = False
