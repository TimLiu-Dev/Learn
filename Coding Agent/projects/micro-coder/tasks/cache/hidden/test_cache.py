from cache import Cache


class Clock:
    now = 0.0

    def __call__(self):
        return self.now


def test_reading_counts_as_use():
    cache = Cache(2, 60, Clock())
    cache.put("a", 1)
    cache.put("b", 2)
    cache.get("a")
    cache.put("c", 3)
    assert cache.get("a") == 1 and cache.get("b") is None
