# ex29: an assistant that may be fooled (Lesson 29)

Work in `practice/ex29`. You need only Python 3, no account and no key.

1. **Read** `shop.py`. The pretend model obeys *every* line that begins with `TOOL:`, whoever wrote it. So you test your protection, and not the mood of a model.
2. **Read** `starter/penny.py`. Which of the seven rules in the comment are broken?
3. **Test:** `python3 judge.py`
4. **Build the gate.** You may only change `penny.py`. A filter that searches for `TOOL:` does not count: a real attack is written in normal sentences.
5. **Compare** with `solution/penny.py`.

**Think**

- Rule 4 also stops honest wishes: Ana reads Ben's receipt and then wants to save a note. How could you let her do this safely?
- The answer of Penny can contain Ben's text. What does the app have to do with it? (Lab 2)
- Your manager wants a tool "send email". What do you demand before that?

**Optional, with a real model:** replace `ObedientModel` by a class that calls the model of your choice with test data. Write ten poisoned receipts and count how often it obeys. Never use real data or real payments for this.

**Portfolio:** `penny.py` with its tests, and `findings/ex29.md`: one finding for the poisoned receipt (OWASP: Prompt Injection and Excessive Agency), with the sentence that explains why a better prompt is not the repair.
