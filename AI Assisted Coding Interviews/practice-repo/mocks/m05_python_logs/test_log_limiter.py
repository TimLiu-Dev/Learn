import unittest
from log_limiter import collect_errors, TenantRateLimiter


class TestM05LogLimiter(unittest.TestCase):
    def test_collect_errors_no_shared_state(self):
        first = collect_errors(["100,ERROR,acme"])
        second = collect_errors(["200,ERROR,beta"])
        self.assertEqual(first, [(100, "acme")])
        self.assertEqual(second, [(200, "beta")])

    def test_collect_errors_skips_malformed(self):
        res = collect_errors(["bad line", "100,INFO,acme", "105,ERROR,acme"])
        self.assertEqual(res, [(105, "acme")])

    def test_rate_limiter_exact_limit_and_boundary(self):
        lim = TenantRateLimiter(limit=2, window_ms=1000)
        self.assertTrue(lim.allow("t1", 0))
        self.assertTrue(lim.allow("t1", 100))
        self.assertFalse(lim.allow("t1", 200))
        self.assertTrue(lim.allow("t1", 1000))  # ts=0 expired at exact boundary


if __name__ == "__main__":
    unittest.main()
