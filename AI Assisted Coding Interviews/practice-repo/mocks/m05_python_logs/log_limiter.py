"""M05 Starter — intentionally contains classic Python AI bugs to audit & fix!"""
from collections import deque


def collect_errors(lines, out=[]):  # BUG 1: mutable default argument!
    for line in lines:
        ts, level, tenant = line.split(",")  # BUG 2: crashes on malformed lines!
        if level == "ERROR":
            out.append((int(ts), tenant))
    return out


class TenantRateLimiter:
    def __init__(self, limit: int, window_ms: int):
        self.limit = limit
        self.window_ms = window_ms
        self._hits = {}

    def allow(self, tenant: str, now_ms: int) -> bool:
        dq = self._hits.setdefault(tenant, deque())
        # BUG 3: off-by-one boundary (uses > instead of >=)
        while dq and now_ms - dq[0] > self.window_ms:
            dq.popleft()
        # BUG 4: permits one extra request (uses <= instead of <)
        if len(dq) <= self.limit:
            dq.append(now_ms)
            return True
        return False
