class Bus:
    def __init__(self):
        self.handlers = {}

    def subscribe(self, name, handler):
        entry = [handler]  # a list of its own, so that the same function can be subscribed twice
        self.handlers.setdefault(name, []).append(entry)

        def unsubscribe():
            self.handlers[name] = [e for e in self.handlers[name] if e is not entry]

        return unsubscribe

    def emit(self, name, data=None):
        first_error = None
        for entry in list(self.handlers.get(name, [])):
            if not any(entry is e for e in self.handlers[name]):
                continue
            try:
                entry[0](data)
            except Exception as error:
                first_error = first_error or error
        if first_error:
            raise first_error
