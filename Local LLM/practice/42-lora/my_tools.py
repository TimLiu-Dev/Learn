"""Your part of the experiment. Check it with: python test_my_tools.py"""
import math
import random


def split_by_template(rows, shares, seed=1):
    """Split rows into parts, for example shares = {"train": 0.8, "valid": 0.1, "test": 0.1}.

    All rows with the same row["template"] must go into the same part.
    Return {"train": [rows], "valid": [rows], "test": [rows]}.
    """
    raise NotImplementedError("split_by_template")


def to_chat(row, system):
    """Return {"messages": [...]} with a system, a user and an assistant message."""
    raise NotImplementedError("to_chat")


def wilson(right, total, z=1.96):
    """95% interval for a success rate, as (low, high) between 0 and 1. The formula is in Lesson 20."""
    raise NotImplementedError("wilson")


def compare(before, after):
    """before and after: lists of True/False for the same cases in the same order.

    Return (repaired, broken): wrong before and right after, right before and wrong after.
    """
    raise NotImplementedError("compare")
