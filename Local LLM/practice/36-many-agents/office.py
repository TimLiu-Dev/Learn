"""Test material: a folder of incident reports in memory, and questions with answers that code can check.

breadth: every report must be read, in any order. The work can be divided.
chain:   each report says which one to read next. The work cannot be divided.
"""
import random
import re

SERVICES = ("login search checkout photos maps chat billing export import reports calendar contacts backup sync "
            "widgets themes translate printer invoice coupons").split()
CAUSES = ["a configuration change", "a full disk", "an expired certificate", "a slow database query", "a wrong feature flag"]
NOISE = ["The team looked at the dashboard and compared it with the week before.", "Support answered {n} messages from customers.",
         "One engineer restarted a server, which did not help.", "A graph showed {n} requests per second at the peak.",
         "The status page was updated {n} minutes after the first alarm.", "An older problem with {n} open tickets was not related.",
         "The on-call person asked a second team for help.", "A test environment was down for {n} minutes, but no customer uses it.",
         "The first guess was {cause}, and it was wrong.", "The review meeting had {n} participants."]


def _report(rng, name, minutes, cause, last_line=""):
    lines = [rng.choice(NOISE).format(n=rng.randint(2, 95), cause=rng.choice(CAUSES)) for _ in range(28)]
    lines.insert(rng.randint(4, 24), f"Customers could not use {name} for {minutes} minutes.")
    lines.insert(rng.randint(4, 24), f"The confirmed cause was {cause}.")
    return f"Incident report: {name}\n\n" + "\n".join(lines) + ("\n" + last_line if last_line else "")


def make_task(kind, seed, size=16):
    """Return (question, files, answer). files: name -> text. answer: a set of words."""
    rng = random.Random(f"{kind}{seed}")
    names = rng.sample(SERVICES, size)
    facts = {n: (rng.randint(5, 90), rng.choice(CAUSES[:3])) for n in names}
    if kind == "breadth":
        cause = CAUSES[0]
        files = {f"{n}.txt": _report(rng, n, *facts[n]) for n in names}
        answer = {n for n, (minutes, c) in facts.items() if minutes > 30 and c == cause}
        question = f"Which services had an incident of more than 30 minutes for customers, with {cause} as the confirmed cause? There is one report for each service."
    else:
        path, others = names[:6], names[6:]
        files = {f"{n}.txt": _report(rng, n, *facts[n]) for n in others}
        for here, there in zip(path, path[1:]):
            wrong = rng.choice(others)
            limit = rng.randint(20, 70)
            longer, shorter = (there, wrong) if facts[here][0] > limit else (wrong, there)
            files[f"{here}.txt"] = _report(rng, here, *facts[here], f"If customers were affected for more than {limit} minutes, the story goes on in {longer}.txt, otherwise in {shorter}.txt.")
        files[f"{path[-1]}.txt"] = _report(rng, path[-1], *facts[path[-1]], "This was the end of the story.")
        answer = {path[-1]}
        question = f"Start with {path[0]}.txt. Follow the story from report to report. In which service does the story end?"
    files = dict(sorted(files.items()))
    return question + " The last line of your answer must be ANSWER: and then only the names, with commas between them.", files, answer


def is_right(text, answer):
    found = re.findall(r"ANSWER:\**\s*(.*)", text or "")
    return bool(found) and set(re.findall(r"[a-z]+", found[-1].lower().replace(".txt", ""))) == answer


def file_tools(files):
    """The tools for one agent. A worker gets only its own files."""
    from agent import tool
    return {
        "list_files": tool("list_files", "Names of all reports.", lambda: "\n".join(files)),
        "read_file": tool("read_file", "Read one report.", lambda name: files[name] if name in files else f"Error: no file {name!r}", name="File name, for example login.txt"),
    }
