"""Test your code:     python3.11 test_router.py
Test the answer:    cd solution && python3.11 ../test_router.py"""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path.cwd()))
from router import NoServer, Request, Server, first_token_in, healthy, longest_prefix, simulate, soonest  # noqa: E402


def fleet(count=3):
    return [Server(f"gpu{i}") for i in range(count)]


class Router(unittest.TestCase):
    def test_1_healthy(self):
        servers = fleet()
        servers[0].down = True
        self.assertEqual([s.name for s in healthy(servers)], ["gpu1", "gpu2"])
        for server in servers:
            server.down = True
        with self.assertRaises(NoServer):
            healthy(servers)

    def test_2_longest_prefix_finds_the_cache(self):
        servers = fleet()
        servers[1].read(Request("a", 1), now=0)
        self.assertEqual(longest_prefix(servers, Request("a", 2), 100).name, "gpu1", "gpu1 has already read the rules of customer a")

    def test_3_longest_prefix_without_any_cache(self):
        servers = fleet()
        servers[0].free_at, servers[1].free_at, servers[2].free_at = 5, 1, 3
        self.assertEqual(longest_prefix(servers, Request("new", 1), 0).name, "gpu1", "nobody knows this prompt, so take the shortest wait")

    def test_4_seconds_to_the_first_token(self):
        server = Server("gpu0")
        self.assertAlmostEqual(first_token_in(server, Request("a", 1), 0), 0.7168, msg="28 blocks of 256 tokens, 10,000 tokens per second")
        server.read(Request("a", 1), now=0)
        self.assertAlmostEqual(first_token_in(server, Request("a", 2), 0.5), 0.2168 + 0.1024, msg="0.2168 s of waiting, then 4 new blocks")

    def test_5_the_estimate_is_what_really_happens(self):
        server = Server("gpu0")
        for number, customer in enumerate("abacab"):
            request = Request(customer, number)
            estimate = first_token_in(server, request, number / 10)
            self.assertAlmostEqual(estimate, server.read(request, number / 10))

    def test_6_soonest_uses_the_cache(self):
        servers = fleet()
        servers[2].read(Request("a", 1), now=0)
        self.assertEqual(soonest(servers, Request("a", 2), 10).name, "gpu2")

    def test_7_soonest_leaves_a_full_server(self):
        servers = fleet()
        servers[2].read(Request("a", 1), now=0)
        servers[2].free_at = 12
        self.assertNotEqual(soonest(servers, Request("a", 2), 10).name, "gpu2", "2 s of waiting are worse than 0.72 s of reading everything again")

    def test_8_nobody_sends_to_a_dead_server(self):
        servers = fleet()
        servers[2].read(Request("a", 1), now=0)
        servers[2].down = True
        for choose in (longest_prefix, soonest):
            self.assertNotEqual(choose(servers, Request("a", 2), 10).name, "gpu2")

    def test_9_one_popular_customer(self):
        by_prefix, by_time = simulate(longest_prefix, hot=0.8), simulate(soonest, hot=0.8)
        self.assertGreater(by_prefix[3], 0.7, "longest_prefix must send the popular customer to one server")
        self.assertLess(by_time[3], 0.55, "soonest must share the popular customer between servers")
        self.assertLess(by_time[2] * 5, by_prefix[2], "soonest must have a much better p95 here")


if __name__ == "__main__":
    unittest.main()
