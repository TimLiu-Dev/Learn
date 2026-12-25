from cache import Cache
from test_cache import Clock


def test_writing_the_same_key_removes_nothing():
    cache = Cache(2, 60, Clock())
    cache.put("a", 1)
    cache.put("b", 2)
    cache.put("b", 3)
    assert cache.get("a") == 1 and cache.get("b") == 3 and len(cache) == 2


def test_reading_does_not_extend_the_time():
    clock = Clock()
    cache = Cache(2, 10, clock)
    cache.put("a", 1)
    clock.now = 8
    assert cache.get("a") == 1
    clock.now = 12
    assert cache.get("a") is None


def test_expired_entry_goes_first():
    clock = Clock()
    cache = Cache(2, 10, clock)
    cache.put("old", 1)
    clock.now = 5
    cache.put("new", 2)
    cache.get("old")
    clock.now = 11
    cache.put("third", 3)
    assert cache.get("new") == 2 and cache.get("third") == 3


def test_stored_none_is_a_value():
    cache = Cache(2, 10, Clock())
    cache.put("a", None)
    assert cache.get("a", "default") is None
