"""Asks you eight short questions, like the first call with a company.

python3 ask.py          eight random questions      python3 ask.py 20      twenty questions
"""
import random
import sys
import time
from pathlib import Path

lines = (Path(__file__).parent / "questions.txt").read_text().splitlines()
questions = [[part.strip() for part in line.split("|")] for line in lines if line and not line.startswith("#")]
number = min(int(sys.argv[1]), len(questions)) if len(sys.argv) > 1 else 8
again = []
for lesson, question, answer in random.sample(questions, number):
    print("\n" + question)
    start = time.monotonic()
    input("   Answer aloud, then press Enter. ")
    seconds = time.monotonic() - start
    print(f"   {seconds:.0f} seconds." + (" Try to stay below 90." if seconds > 90 else ""))
    print("   A good answer contains: " + answer)
    if input("   Were you good? y or n: ").strip().lower() != "y":
        again.append((lesson, question))
print(f"\n{number - len(again)} of {number}.")
for lesson, question in again:
    print("Repeat " + (f"Lesson {lesson}" if lesson != "0" else "for yourself") + ": " + question)
