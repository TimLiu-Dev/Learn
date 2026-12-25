"""Compares verdicts.txt with the model answer:  python3 check.py          Explanations: python3 check.py --explain"""
import base64
import json
import sys
from pathlib import Path

ANSWERS = json.loads(base64.b64decode("eyIxIjogWyJyZWFsIiwgIkxpbmVzIDcgdG8gMTI6IG9ubHkgY2VudHMgPD0gMCBpcyBjaGVja2VkLiBBbnkgdXNlciBjYW4gY3JlYXRlIG1vbmV5LiBUaGUgd29yc3QgcHJvYmxlbSBpbiB0aGlzIGZpbGUuIl0sICIyIjogWyJ3cm9uZyIsICJMaW5lIDE2OiB0aGUgcXVlcnkgaGFzIGEgPyBhbmQgY29kZSBpcyBhIHBhcmFtZXRlci4iXSwgIjMiOiBbInJlYWwiLCAiTGluZSAzNzogc29ydCBpcyBnbHVlZCBpbnRvIHRoZSBTUUwgdGV4dC4gQSBuYW1lIG9mIGEgY29sdW1uIGNhbm5vdCBiZSBhIHBhcmFtZXRlciwgc28gdXNlIGEgZml4ZWQgbGlzdC4iXSwgIjQiOiBbIndyb25nIiwgIkxpbmUgMjA6IG9uZSBVUERBVEUgd2l0aCB0aGUgY29uZGl0aW9uIHVzZWRfYnkgSVMgTlVMTC4gVGhlIGRhdGFiYXNlIGxldHMgb25seSBvbmUgcmVxdWVzdCB3aW4uIl0sICI1IjogWyJyZWFsIiwgIkxpbmUgMTA6IGEgc2VlZCBmcm9tIHRoZSBjbG9jayBjYW4gYmUgdHJpZWQgb3V0LCBhbmQgOTAwLDAwMCBjb2RlcyBhcmUgZmV3LiBVc2UgU2VjdXJlUmFuZG9tIGFuZCBhdCBsZWFzdCAxMjggYml0cy4iXSwgIjYiOiBbIndyb25nIiwgIkxpbmUgMzE6IGNyZWF0ZWRCeSBpcyBjb21wYXJlZCB3aXRoIHRoZSBjYWxsZXIuIHNob3cgbG9hZHMgaXQsIGRlbGV0ZSBjaGVja3MgaXQuIl0sICI3IjogWyJyZWFsIiwgIkxpbmVzIDIwIHRvIDIzOiB0d28gdXBkYXRlcyB3aXRob3V0IEBUcmFuc2FjdGlvbmFsLiBBIHVzZXIgbG9zZXMgdGhlIHZvdWNoZXIgaWYgdGhlIHNlY29uZCBvbmUgZmFpbHMuIl0sICI4IjogWyJ3cm9uZyIsICJMaW5lIDIxOiB0aGUgc2FtZSBtZXNzYWdlIGZvciBib3RoIGNhc2VzLiJdLCAiOSI6IFsid3JvbmciLCAiTGluZSA5IHJlZnVzZXMgMCBhbmQgbmVnYXRpdmUgYW1vdW50cy4iXSwgIjEwIjogWyJoYXJtbGVzcyIsICJMaW5lIDI0OiB0aGUgY29kZSBpcyB3b3J0aGxlc3MgYWZ0ZXIgaXQgd2FzIHVzZWQuIFRoZSBsb2cgZW50cnkgaXMgdXNlZnVsIGZvciBzdXBwb3J0LiJdfQ=="))
lines = [x.split("=", 1) for x in (Path(__file__).parent / "verdicts.txt").read_text().splitlines() if "=" in x and not x.startswith("#")]
given = {n.strip(): text.strip() for n, text in lines}
right = done = 0
for number, (verdict, why) in ANSWERS.items():
    text = given.get(number, "")
    mine = text.split()[0].strip(",.:").lower() if text else ""
    if mine not in ("real", "harmless", "wrong"):
        print(f"   ?  {number}: no verdict yet")
        continue
    done += 1
    right += mine == verdict
    print(("  ok  " if mine == verdict else "  no  ") + number + ("" if len(text.split()) >= 5 else ": please add your evidence") + (f"\n        {verdict}: {why}" if "--explain" in sys.argv else ""))
real = sum(v == "real" for v, _ in ANSWERS.values())
print(f"\nYou: {right} of {len(ANSWERS)} verdicts are right.")
if done == len(ANSWERS):
    print(f"The AI reviewer: {real} of {len(ANSWERS)} claims were real. Precision {real / len(ANSWERS):.0%}.")
    print("It also missed at least one problem. Which one? The answer is at the end of --explain.")
    if "--explain" in sys.argv:
        print("Missed: show has no limit for attempts and no check of the caller, so codes can be tried out one after the other. It makes claim 5 much worse.")
sys.exit(0 if right == len(ANSWERS) else 1)
