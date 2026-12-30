"""A graph engine in about 40 lines: the answer to the lab of Lesson 34. LangGraph has the same ideas, and much more."""
END = "END"


class StepLimit(Exception):
    pass


class Graph:
    def __init__(self, reducers=None):
        self.nodes = {}                 # name -> function(state) that returns a dict of changes
        self.edges = {}                 # name -> list of targets: a name, or a router(state) that returns names
        self.reducers = reducers or {}  # key -> function(old, new). A key without a reducer is overwritten

    def add_node(self, name, work):
        self.nodes[name] = work
        self.edges[name] = []

    def add_edge(self, start, target):
        self.edges[start].append(target)

    def merge(self, state, updates):
        """Join the changes of all nodes that ran in the same step."""
        new, written = dict(state), set()
        for update in updates:
            for key, value in update.items():
                if key in self.reducers:
                    new[key] = self.reducers[key](new[key], value) if key in new else value
                elif key in written:
                    raise ValueError(f"two parallel nodes wrote {key!r}, and it has no reducer")
                else:
                    new[key] = value
                    written.add(key)
        return new

    def next_nodes(self, active, state):
        found = []
        for name in active:
            for target in self.edges[name]:
                names = target(state) if callable(target) else target
                for n in [names] if isinstance(names, str) else names:
                    if n != END and n not in found:
                        found.append(n)
        return found

    def run(self, first, state, max_steps=20):
        """Return (final state, path). The path has one list of names for each step."""
        active, path = [first], []
        while active:
            if len(path) >= max_steps:
                raise StepLimit(f"stopped after {max_steps} steps, next: {active}")
            updates = [self.nodes[name](dict(state)) for name in active]  # all of them see the same state
            state = self.merge(state, updates)
            path.append(active)
            active = self.next_nodes(active, state)
        return state, path
