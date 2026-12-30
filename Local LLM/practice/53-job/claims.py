"""Find sentences in a CV that you cannot prove.

A line of the CV ends with the names of its evidence:   Tested 3 models with 40 own cases. [bench]
"""
import re


def numbers(text):
    """All numbers of the text as float. "Qwen4", "p95" and "A3B" are names, not numbers.

    "1,200 requests, 40% and 3.2x" -> [1200.0, 40.0, 3.2]
    """
    raise NotImplementedError("numbers")


def split_tags(line):
    """("Tested 3 models.", ["bench"]) for "Tested 3 models. [bench]" """
    raise NotImplementedError("split_tags")


def problems(line, evidence):
    """A list of texts, one for each problem. Empty if the line can be proven.

    evidence: {"bench": {"numbers": [3, 40], "file": "report.md", "conditions": "..."}}
    - no tag at all:                          "no evidence"
    - a tag that is not in evidence:          "unknown evidence: NAME"
    - a number that no tagged evidence has:   "no proof for 41"
    """
    raise NotImplementedError("problems")
