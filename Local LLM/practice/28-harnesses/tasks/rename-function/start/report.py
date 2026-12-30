import store

LOADERS = {"orders": "get_data"}


def report(path):
    rows = getattr(store, LOADERS["orders"])(path)
    return sum(int(amount) for _, amount in rows)
