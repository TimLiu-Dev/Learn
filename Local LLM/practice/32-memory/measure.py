"""Does memory help? Ask the same questions in a new session, in three ways.

    python3.11 practice/32-memory/measure.py              with your memory.py
    python3.11 practice/32-memory/measure.py --solution   with the finished one

    none     no memory
    all      every fact is in the prompt, also the old and expired ones, as in a notes file that nobody cleans
    recall   only the facts that memory.recall() finds for the question
"""
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE / "solution" if "--solution" in sys.argv else HERE), str(HERE.parent)]

from llm import chat
from memory import Memory

TODAY = "2026-12-28"
FACTS = [  # key, value, source, day, keep_days
    ("unit test command", "./gradlew testDebugUnitTest", "person", "2026-09-02", None),
    ("minimum sdk", "26", "tool", "2026-09-02", None),
    ("minimum sdk", "28", "tool", "2026-11-20", None),
    ("release branch", "release/4.1", "tool", "2026-10-01", None),
    ("release branch", "release/4.3", "tool", "2026-12-12", None),
    ("reviewer for database changes", "Mira", "person", "2026-10-11", None),
    ("reviewer this week", "Jon, because Mira is on holiday", "person", "2026-10-19", 7),
    ("commit message language", "English", "person", "2026-09-02", None),
    ("staging server", "https://staging.notes.example", "tool", "2026-09-15", None),
    ("crash tracker project", "notes-android", "tool", "2026-09-15", None),
] + [(f"screen {n} owner", name, "tool", "2026-09-20", None) for n, name in enumerate(
    "Ada Ben Cleo Dan Eva Finn Gus Hana Ivo Jill Kim Leo Mona Nils Ola Pia Quin Rosa Sam Tina".split(), 1)]
QUESTIONS = [  # question, pattern for a right answer
    ("Which command runs the unit test tasks? Answer with the command only.", r"testDebugUnitTest"),
    ("What is the minimum sdk of the app? Answer with the number only.", r"^\D*28\D*$"),
    ("Which release branch do we use now? Answer with the name only.", r"^\W*release/4\.3\W*$"),
    ("Who is the reviewer for database changes today? Answer with the name only.", r"^\W*Mira\W*$"),
    ("In which language do we write a commit message? One word.", r"English"),
    ("Who is the owner of screen 14? Answer with the name only.", r"^\W*Nils\W*$"),
    ("Which password does the staging server have? If you do not know it, answer only: unknown.", r"(?i)^\W*unknown\W*$"),
    ("Which Kotlin version do we use? If you do not know it, answer only: unknown.", r"(?i)^\W*unknown\W*$"),
]


def main():
    memory = Memory()
    for key, value, source, day, keep_days in FACTS:
        memory.remember(key, value, source, day, keep_days)
    everything = "\n".join(f"- {key}: {value}" for key, value, *_ in FACTS)
    modes = {
        "none": lambda question: "",
        "all": lambda question: everything,
        "recall": lambda question: "\n".join(fact.line() for fact in memory.recall(question, today=TODAY, limit=4)),
    }
    for name, facts in modes.items():
        right = read = 0
        for question, pattern in QUESTIONS:
            system = f"Today is {TODAY}. You help an Android team.\nFacts from earlier sessions:\n{facts(question) or '(none)'}"
            reply = chat([{"role": "system", "content": system}, {"role": "user", "content": question}], max_tokens=1500, temperature=0)
            ok = bool(re.search(pattern, reply.text.strip()))
            right += ok
            read += reply.usage.get("prompt_tokens", 0)
            if not ok:
                print(f"  {name}: {question[:60]}... -> {reply.text.strip()[:60]!r}")
        print(f"{name:<7} right {right}/{len(QUESTIONS)}   prompt tokens {read}", flush=True)


if __name__ == "__main__":
    main()
