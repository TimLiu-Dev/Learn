"""The answer."""
import re

COMMAND = re.compile(r"NONE|CALL .+|TIMER \d+|ALARM \d\d:\d\d [A-Z]+|REMIND \d\d:\d\d [A-Z]+ \| .+")


def clean(answer):
    """The model writes an empty thinking block first. Remove it."""
    return answer.split("</think>")[-1].strip()


def format_reward(answer, command):
    """The first idea: one point if the answer looks like a command. The lesson shows what goes wrong."""
    return 1.0 if COMMAND.fullmatch(clean(answer)) else 0.0


def make_pair(system, request, command, answer):
    answer = clean(answer)
    if answer == command:
        return None
    return {"system": system, "prompt": request, "chosen": command, "rejected": answer}


def correct_reward(answer, command):
    answer = clean(answer)
    if answer == command:
        return 1.0
    got, want = answer.split(), command.split()
    if not COMMAND.fullmatch(answer) or got[0] != want[0]:
        return 0.0
    return 0.5 * sum(a == b for a, b in zip(got, want)) / max(len(got), len(want))
