# ex31: two days in the log (Lesson 31)

Work in `practice/ex31`. You need only Python 3. All names and addresses are invented.

1. `python3 make_log.py` creates `access.jsonl` with 3,664 lines.
2. **First with your hands.** `head -3 access.jsonl`, and `grep wrong_password access.jsonl | wc -l`. How would you find something suspicious, without a program?
3. **Test:** `python3 judge.py`
4. **Complete** `starter/detect.py`. The first function has a bug that would wake up a whole office.
5. **Compare** with `solution/detect.py`. Then run it: `python3 solution/detect.py`

## The incident

Write three short documents in `findings/ex31.md`:

- **Timeline:** time, fact, source. Only what the log shows.
- **Actions for the first hour:** for each of the three accounts. Which one is the most urgent, and why? What about the changed email address?
- **Review without blame:** What did our protection not see? Three improvements, each with a name and a date.

**Think**

- The attacker came back after five hours from a new address. Which simple measure at 02:20 would have prevented the payment?
- The second payment was refused. By which control? Would you have had an alert for it?
- The rule "an address that nobody used before" has a weakness. When does it accuse an honest user?
- 48,000 cents are 480 euros. Who has to be told?

**Portfolio:** the detection with its tests, and the three documents. In interviews, "tell me about an incident" is a common question. Say clearly that this one was an exercise.
