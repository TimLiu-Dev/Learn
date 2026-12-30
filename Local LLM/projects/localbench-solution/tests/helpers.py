from localbench.config import Config, Plan, Target


def target(base, name="mac", **changes):
    return Target(**{"name": name, "base": base, "model": "fake", "machine": "test machine", "runtime": "fake", "settings": "none", **changes})


def config(folder, *targets, **plan):
    return Config(Plan(**{"repeats": 2, "write_tokens": 20, "prompt_tokens": (100,), "parallel": (1, 2), "timeout": 5, **plan}), targets, folder)


CASE = {"id": "calc-1", "category": "calculate", "split": "dev", "group": "calc-1", "prompt": "What is 17*23? Reply with only the number.",
        "checks": [{"type": "number", "value": 391}], "good_answer": "391"}
