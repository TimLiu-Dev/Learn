"""Make training sentences with the correct command for each.

    python make_data.py            writes data/train.jsonl, valid.jsonl and test.jsonl

The rules of the app:
  ALARM HH:MM DAY      TIMER MINUTES      REMIND HH:MM DAY | task      CALL name      NONE
  DAY is TODAY, TOMORROW, MON ... SUN. No day in the sentence means TODAY.
  Without a.m., p.m. or a part of the day, hours 1 to 5 mean the afternoon. All other hours stay as spoken.
"""
import json
import random
from pathlib import Path

from templates import NAMES, TASKS, TEMPLATES

HERE = Path(__file__).parent
SYSTEM = "Turn the request into one app command."
WORDS = "zero one two three four five six seven eight nine ten eleven twelve".split()
DAYS = {"Monday": "MON", "Tuesday": "TUE", "Wednesday": "WED", "Thursday": "THU", "Friday": "FRI", "Saturday": "SAT", "Sunday": "SUN"}


def spoken_time(rng, part):
    """Words for a time, and the time as HH:MM. part: None, "morning", "afternoon", "evening" or "night"."""
    if part is None and rng.random() < 0.15:  # 24-hour clock
        hour, minute = rng.randint(13, 22), rng.choice([0, 5, 10, 15, 20, 30, 40, 45, 50])
        return f"{hour}:{minute:02d}", f"{hour:02d}:{minute:02d}"
    if part is None and rng.random() < 0.04:
        return "noon", "12:00"
    hour = rng.randint(*{None: (1, 12), "morning": (5, 11), "afternoon": (1, 5), "evening": (5, 10), "night": (8, 11)}[part])
    minute = rng.choice([0, 0, 0, 10, 15, 20, 30, 30, 40, 45, 50])
    late = part in ("afternoon", "evening", "night")
    suffix = ""
    if part is None and rng.random() < 0.35:
        late = rng.random() < 0.5
        suffix = rng.choice([" pm", " p.m."] if late else [" am", " a.m."])
        real = hour % 12 + (12 if late else 0)
    elif part is None:
        real = hour + 12 if hour <= 5 else hour
    else:
        real = hour + 12 if late else hour
    number = rng.choice([str(hour), WORDS[hour]])
    after = WORDS[hour % 12 + 1]
    styles = {
        0: [number, number, f"{number} o'clock"],
        15: [f"quarter past {WORDS[hour]}", f"{hour}:15"],
        30: [f"half past {WORDS[hour]}", f"{hour}:30", f"{WORDS[hour]} thirty"],
        45: [f"quarter to {after}", f"{hour}:45"],
    }.get(minute, [f"{hour}:{minute:02d}"])
    words = rng.choice(styles)
    if suffix and ("past" in words or "to " in words or "clock" in words):
        words = f"{hour}:{minute:02d}"
    return words + suffix, f"{real:02d}:{minute:02d}"


def spoken_when(rng):
    """For example ("tomorrow at half past six", "18:30 TOMORROW")."""
    day_words, day = rng.choice([("", "TODAY"), ("", "TODAY"), ("today", "TODAY"), ("tomorrow", "TOMORROW"), ("tomorrow", "TOMORROW"), ("", None), ("", None)])
    if day is None:
        name = rng.choice(list(DAYS))
        day_words, day = rng.choice(["on ", "on ", "this ", "next "]) + name, DAYS[name]
    part = rng.choice([None, None, "morning", "afternoon", "evening", "night"])
    words, time = spoken_time(rng, part)
    if part == "night" and day_words == "":
        return rng.choice([f"tonight at {words}", f"at {words} tonight"]), f"{time} {day}"
    clock = f"at {words}"
    if part and day != "TODAY" and rng.random() < 0.6:
        day_words += f" {part}"  # "tomorrow evening"
    elif part:
        clock += " at night" if part == "night" else f" in the {part}"
    pieces = [day_words, clock] if rng.random() < 0.5 else [clock, day_words]
    return " ".join(p for p in pieces if p), f"{time} {day}"


def spoken_minutes(rng):
    kind = rng.random()
    if kind < 0.6:
        n = rng.choice([1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 18, 20, 22, 25, 30, 35, 40, 45, 50, 55, 75, 90])
        word = WORDS[n] if n <= 12 and rng.random() < 0.5 else str(n)
        return f"{word} minute{'s' if n > 1 else ''}", n
    if kind < 0.7:
        return rng.choice([("half an hour", 30), ("a quarter of an hour", 15), ("three quarters of an hour", 45), ("an hour", 60)])
    hours = rng.randint(1, 4)
    word = rng.choice([str(hours), WORDS[hours]]) + (" hours" if hours > 1 else " hour")
    if kind < 0.8:
        return word, hours * 60
    if kind < 0.9:
        return ("an hour and a half", 90) if hours == 1 else (f"{WORDS[hours]} and a half hours", hours * 60 + 30)
    extra = rng.choice([5, 10, 15, 20, 30, 40, 45])
    return f"{word} and {extra} minutes", hours * 60 + extra


def make_row(rng, kind, template):
    """One sentence with its command. `template` stays in the row, so that you can split by it."""
    text, command = template, kind
    if "{when}" in template or "{for}" in template:
        words, value = spoken_when(rng)
        text = text.replace("{when}", words).replace("{for}", words.removeprefix("at "))
        command += f" {value}"
    if "{minutes}" in template:
        words, value = spoken_minutes(rng)
        text, command = text.replace("{minutes}", words), f"TIMER {value}"
    if "{name}" in template:
        name = rng.choice(NAMES)
        text, command = text.replace("{name}", name), f"CALL {name}"
    if "{task}" in template:
        task = rng.choice(TASKS)
        text, command = text.replace("{task}", task), f"{command} | {task}"
    if rng.random() < 0.5:
        text = text[0].upper() + text[1:]
    if rng.random() < 0.3:
        text += "."
    return {"request": text, "command": command, "template": f"{kind}: {template}"}


def make_rows(count, seed=1):
    rng = random.Random(seed)
    share = {"ALARM": 0.27, "TIMER": 0.2, "REMIND": 0.33, "CALL": 0.08, "NONE": 0.12}
    kinds = rng.choices(list(share), weights=list(share.values()), k=count)
    rows = [make_row(rng, kind, rng.choice(TEMPLATES[kind])) for kind in kinds]
    return list({row["request"]: row for row in rows}.values())  # every sentence only once


def write_jsonl(path, rows):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("".join(json.dumps(row, ensure_ascii=False) + "\n" for row in rows))


if __name__ == "__main__":
    from my_tools import split_by_template, to_chat

    rows = make_rows(1500)
    parts = {"train": [], "valid": [], "test": []}
    for kind in TEMPLATES:  # one kind after the other, so that every part has all five kinds
        some = split_by_template([row for row in rows if row["template"].startswith(kind)], {"train": 0.8, "valid": 0.1, "test": 0.1})
        for name in parts:
            parts[name] += some[name]
    for name, part in parts.items():
        write_jsonl(HERE / "data" / f"{name}.jsonl", [to_chat(row, SYSTEM) for row in part])
        print(f"{name}: {len(part)} sentences from {len({row['template'] for row in part})} templates")
