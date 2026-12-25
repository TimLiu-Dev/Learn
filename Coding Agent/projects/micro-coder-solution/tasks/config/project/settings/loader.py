from settings.defaults import DEFAULTS
from settings.merge import merge

CUSTOMERS = {
    "acme": {"theme": {"color": "red"}, "features": ["search", "export"]},
    "birch": {"theme": {"font": {"size": 18}}, "limits": None},
    "cedar": {},
}


def load(customer):
    return merge(DEFAULTS, CUSTOMERS[customer])
