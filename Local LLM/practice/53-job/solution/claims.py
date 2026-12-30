"""Find sentences in a CV that you cannot prove. This is the answer: write your own version first."""
import re


def numbers(text):
    found = []
    for word in re.split(r"[\s/–]+", text):
        word = word.strip(".,;:()%x×~").replace(",", "")
        if word[:1].isdigit():
            try:
                found.append(float(word))
            except ValueError:
                pass  # "4-bit" or "8x7B" is a name
    return found


def split_tags(line):
    tags = re.findall(r"\[([\w-]+)\]", line)
    return re.sub(r"\s*\[[\w-]+\]", "", line).strip(), tags


def problems(line, evidence):
    text, tags = split_tags(line)
    if not tags:
        return ["no evidence"]
    found = [f"unknown evidence: {tag}" for tag in tags if tag not in evidence]
    proven = {float(n) for tag in tags if tag in evidence for n in evidence[tag]["numbers"]}
    return found + [f"no proof for {n:g}" for n in numbers(text) if n not in proven]
