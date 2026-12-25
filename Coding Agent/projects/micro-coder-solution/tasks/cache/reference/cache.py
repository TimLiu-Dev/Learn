import time


class Cache:
    def __init__(self, size, ttl, clock=time.monotonic):
        self.size, self.ttl, self.clock = size, ttl, clock
        self._data = {}

    def _remove_expired(self):
        now = self.clock()
        self._data = {k: v for k, v in self._data.items() if now - v[1] < self.ttl}

    def put(self, key, value):
        self._remove_expired()
        self._data.pop(key, None)
        if len(self._data) >= self.size:
            self._data.pop(next(iter(self._data)))
        self._data[key] = (value, self.clock())

    def get(self, key, default=None):
        self._remove_expired()
        if key not in self._data:
            return default
        entry = self._data.pop(key)
        self._data[key] = entry
        return entry[0]

    def __len__(self):
        self._remove_expired()
        return len(self._data)
