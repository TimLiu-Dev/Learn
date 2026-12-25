"""Checks answers.txt:  python3 check.py"""
import hashlib
import re
import sys
from pathlib import Path

RIGHT = {'1': ['59374b844be939cb', '0cfd1368b9f155c9', '3f552d2d113bc9ca', 'd62d2eab4d3c14f9'],
         '2': ['f7d1ac9c2069a282'],
         '3': ['90f5cbf9d80ff21f'],
         '4': ['c657e9115ea2446c', '634e23ee614dfbb1', '18c94692b9d1a4d8', '57a1f45eb16fb8a3'],
         '5': ['fe13dda610c0151a', 'f96507d2131802f7', '0b2dd2cce6edee24'],
         '6': ['44d0e7a98b36a12d']}

text = (Path(__file__).parent / "answers.txt").read_text()
given = {m[1]: m[2].strip().strip("\"'`").lower() for m in re.finditer(r"^(\d)[^=\n]*=[ \t]*(.*)$", text, re.M)}
right = 0
for number, hashes in RIGHT.items():
    answer = given.get(number, "")
    ok = hashlib.sha256(f"ex21|{number}|{answer}".encode()).hexdigest()[:16] in hashes
    right += ok
    print(number, "ok" if ok else "not yet" if answer else "empty")
print(f"\n{right} of {len(RIGHT)}")
sys.exit(0 if right == len(RIGHT) else 1)
