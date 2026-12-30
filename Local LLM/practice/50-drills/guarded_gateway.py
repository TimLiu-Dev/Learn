"""Your gateway from Lesson 45 with a circuit breaker for each model server. Same arguments as gateway.py."""
import os
import sys
from pathlib import Path

here = Path(__file__).parent
part = "solution" if os.environ.get("SOLUTION") else ""
sys.path[:0] = [str(here / part), str(here.parent / "45-gateway" / part)]
import gateway  # noqa: E402
from guards import Breaker  # noqa: E402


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

if __name__ == "__main__":
    import argparse
    import logging

    import uvicorn

    parser = argparse.ArgumentParser()
    parser.add_argument("config")
    parser.add_argument("--port", type=int, default=9000)
    a = parser.parse_args()
    logging.basicConfig(level=logging.INFO, format="%(message)s")
    logging.getLogger("httpx").setLevel(logging.WARNING)
    app = gateway.create_app(gateway.load(a.config), observers=[lambda record: app.state.gateway.after(record)])
    uvicorn.run(app, port=a.port, log_level="warning")
