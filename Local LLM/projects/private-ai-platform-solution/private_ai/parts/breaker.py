"""A circuit breaker for each model server: after some failures in a row, leave it alone for a while.

Importing this file is enough: create_app of gateway.py then builds the guarded gateway.
"""
import time

from . import gateway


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


class GuardedGateway(gateway.Gateway):
    def __init__(self, *args):
        super().__init__(*args)
        self.breakers = {name: Breaker(failures=3, rest=5) for name in self.upstreams}

    async def ask(self, target, body, traceparent):
        breaker = self.breakers[target["upstream"]]
        if not breaker.allow():
            raise gateway.UpstreamFailed("full")  # if no other server can answer, the client gets 503 and may try again
        try:
            return await super().ask(target, body, traceparent)
        except gateway.UpstreamFailed as error:
            # A busy server is not a broken server.
            breaker.no_result() if str(error) in ("full", "HTTP 429") else breaker.failure()
            raise
        except BaseException:  # the client went away, or the request itself was wrong
            breaker.no_result()
            raise

    def after(self, record):
        """Called at the end of every request. Only a complete answer is a success, not a first token."""
        if record.status == 200:
            breaker = self.breakers[record.upstream]
            if not record.error:
                breaker.success()
            elif record.error.startswith("broken"):
                breaker.failure()
            else:
                breaker.no_result()


gateway.Gateway = GuardedGateway  # create_app now builds this one
