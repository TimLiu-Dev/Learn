# ex41: follow the attacker (Lesson 41, optional)

Work in `practice/ex41`. You need only Python 3. The log is invented, and has fewer fields than a real one. It is the copy from the separate log account. That is why it continues after the attacker switched off the log of the normal account.

1. `python3 make_log.py` creates `audit.jsonl`.
2. **First with your hands,** 15 minutes: `grep AccessDenied audit.jsonl | tail -20`, then follow the address. Write down what you see.
3. **Test:** `python3 judge.py`
4. **Complete** `starter/detect.py`, first `alerts`, then `trace`.
5. **Run:** `python3 starter/detect.py`. Compare the story with your notes from step 2. What did you miss?
6. **Compare** with `solution/detect.py`.

## The clean-up plan

Write `findings/ex41.md`:

- **At the same moment:** which identities and keys do you switch off? There are three identities.
- **Remove:** what did the attacker create or change? One of the changes is not a key. (Look for `ModifySnapshotAttribute`.)
- **Replace:** which secret was read?
- **Not known:** the log shows `GetObject`, but not which file. What do you tell the people whose data was in there? And what would you not know at all without the separate log account?

**Think:** the first alert rings at 02:14:00, the log was switched off at 02:16:50, and the first file was taken at 02:19. How much time does a person need to react? Which action may a program take on its own, at night, without a person?

**Portfolio:** the detection with its tests, and the plan.
