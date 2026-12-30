"""The answer. Copy it over ../my_tools.py if you want to run the rest without your own code."""
import math
import random


def split_by_template(rows, shares, seed=1):
    templates = sorted({row["template"] for row in rows})  # sorted: the same order in every run
    random.Random(seed).shuffle(templates)
    parts, start = {}, 0
    for name, share in shares.items():
        end = start + round(len(templates) * share)
        if name == list(shares)[-1]:
            end = len(templates)  # the last part takes what rounding left over
        chosen = set(templates[start:end])
        parts[name] = [row for row in rows if row["template"] in chosen]
        start = end
    return parts


def to_chat(row, system):
    return {"messages": [
        {"role": "system", "content": system},
        {"role": "user", "content": row["request"]},
        {"role": "assistant", "content": row["command"]},
    ]}


def wilson(right, total, z=1.96):
    p = right / total
    middle = (p + z * z / (2 * total)) / (1 + z * z / total)
    half = z * math.sqrt(p * (1 - p) / total + z * z / (4 * total * total)) / (1 + z * z / total)
    return middle - half, middle + half


def compare(before, after):
    repaired = sum(new and not old for old, new in zip(before, after))
    broken = sum(old and not new for old, new in zip(before, after))
    return repaired, broken
