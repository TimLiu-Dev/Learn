"""A router in front of several copies of one model.

    python3 router.py              compare three ways to choose a server
    python3 router.py --hot 0.1    one customer sends 10% of all requests

The servers are simulated. Only the reading of prompts takes time here, writing is left out.
All sizes and speeds are invented round numbers. Change them to your own measurements.
"""
import argparse
import random

BLOCK = 256           # tokens in one block of the prefix cache
READ_SPEED = 10_000   # tokens that one server reads in a second
CACHE = 100           # blocks that one server can keep


class NoServer(Exception):
    """No server can take the request."""


class Request:
    """`blocks` is a list of block names. Two prompts with the same beginning start with the same names."""

    def __init__(self, customer, number, rules=24, question=4):
        self.blocks = [f"{customer}/{i}" for i in range(rules)] + [f"question {number}/{i}" for i in range(question)]
        self.tokens = len(self.blocks) * BLOCK


class Server:
    def __init__(self, name):
        self.name = name
        self.down = False
        self.free_at = 0.0   # the second at which all prompts so far are read
        self.cache = {}      # block name -> True. The oldest use comes first (Lesson 14).
        self.requests = 0

    def cached_tokens(self, request):
        """Tokens at the beginning of this prompt that the server does not have to read."""
        found = 0
        for block in request.blocks:
            if block not in self.cache:
                break
            found += BLOCK
        return found

    def waiting(self, now):
        """Seconds until the server can start with a new prompt."""
        return max(0.0, self.free_at - now)

    def read(self, request, now):
        """Read the prompt. Return the seconds until the first token."""
        new = request.tokens - self.cached_tokens(request)
        self.free_at = max(now, self.free_at) + new / READ_SPEED
        for block in request.blocks:
            self.cache.pop(block, None)
            self.cache[block] = True
        while len(self.cache) > CACHE:
            del self.cache[next(iter(self.cache))]
        self.requests += 1
        return self.free_at - now


# ---------- your part ----------

def healthy(servers):
    """The servers that are not down. Raise NoServer if there is none."""
    up = [s for s in servers if not s.down]
    if not up:
        raise NoServer("all servers are down")
    return up


def longest_prefix(servers, request, now):
    """The healthy server that has most of this prompt in its cache. If several have the same number of
    tokens (for example 0), take the one with the shortest wait."""
    return max(healthy(servers), key=lambda s: (s.cached_tokens(request), -s.waiting(now)))


def first_token_in(server, request, now):
    """Seconds until the first token, if this server gets the request: waiting, then reading what is not cached."""
    return server.waiting(now) + (request.tokens - server.cached_tokens(request)) / READ_SPEED


def soonest(servers, request, now):
    """The healthy server that gives the first token first."""
    return min(healthy(servers), key=lambda s: first_token_in(s, request, now))


# ---------- the comparison: nothing to change ----------

def round_robin():
    """One after the other. This is what a simple load balancer does."""
    turn = -1

    def choose(servers, request, now):
        nonlocal turn
        turn += 1
        up = healthy(servers)
        return up[turn % len(up)]
    return choose


def simulate(choose, hot=0.6, rate=15, servers=4, customers=12, count=2000, seed=1):
    """Send `count` requests. Return the share from the cache, TTFT median and p95, and the share of the busiest server."""
    dice, now = random.Random(seed), 0.0
    fleet, waits, cached, tokens = [Server(f"gpu{i}") for i in range(servers)], [], 0, 0
    for number in range(count):
        now += dice.expovariate(rate)
        customer = 0 if dice.random() < hot else dice.randrange(1, customers)
        request = Request(f"customer {customer}", number)
        server = choose(fleet, request, now)
        cached += server.cached_tokens(request)
        tokens += request.tokens
        waits.append(server.read(request, now))
    waits.sort()
    return cached / tokens, waits[count // 2], waits[int(count * 0.95)], max(s.requests for s in fleet) / count


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--hot", type=float, default=0.6, help="share of the requests that come from one customer")
    parser.add_argument("--rate", type=float, default=15, help="requests per second")
    args = parser.parse_args()
    print(f"4 servers, {args.rate:g} requests per second, {args.hot:.0%} of them from one customer\n")
    print(f"{'':16}{'from cache':>11}{'TTFT median':>13}{'TTFT p95':>11}{'busiest server':>16}")
    for name, choose in (("round robin", round_robin()), ("longest prefix", longest_prefix), ("soonest", soonest)):
        share, median, p95, busiest = simulate(choose, args.hot, args.rate)
        print(f"{name:16}{share:>11.0%}{median:>11.2f} s{p95:>9.2f} s{busiest:>16.0%}")
