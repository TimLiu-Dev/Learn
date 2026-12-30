"""Your part: preference pairs for DPO and a reward for GRPO. Check it with: python test_my_rewards.py"""
import re

COMMAND = re.compile(r"NONE|CALL .+|TIMER \d+|ALARM \d\d:\d\d [A-Z]+|REMIND \d\d:\d\d [A-Z]+ \| .+")


def clean(answer):
    """The model writes an empty thinking block first. Remove it."""
    return answer.split("</think>")[-1].strip()


def format_reward(answer, command):
    """The first idea: one point if the answer looks like a command. The lesson shows what goes wrong."""
    return 1.0 if COMMAND.fullmatch(clean(answer)) else 0.0


def make_pair(system, request, command, answer):
    """A row for DPO: {"system", "prompt", "chosen", "rejected"}. None if the answer is already right.

    chosen is the correct command, rejected is the cleaned wrong answer of the model.
    """
    raise NotImplementedError("make_pair")


def correct_reward(answer, command):
    """A reward that you cannot win with a wrong answer.

    1.0  the answer is exactly the command
    0.0  the answer is not a command, or its first word (ALARM, TIMER ...) is wrong
    between 0 and 0.5: the first word is right. 0.5 x share of the words that are right, by position.
         Divide by the longer of the two texts, so that extra words do not help.
    """
    raise NotImplementedError("correct_reward")
