import time


class Cache:
    def __init__(self, size, ttl, clock=time.monotonic):
        self.size, self.ttl, self.clock = size, ttl, clock
        self._data = {}

    def put(self, key, value):
        if len(self._data) >= self.size:
            self._data.pop(next(iter(self._data)))
        self._data[key] = (value, self.clock())

    def get(self, key, default=None):
        if key not in self._data:
            return default
        value, written = self._data[key]
        if self.clock() - written > self.ttl:
            return default
        self._data[key] = (value, self.clock())
        return value

    def __len__(self):
        return len(self._data)
