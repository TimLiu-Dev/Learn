# ex37: who can become an administrator? (Lesson 37, optional)

Work in `practice/ex37`. You need only Python 3, no cloud account. All names are invented. The format is a little simpler than in the real cloud.

1. **Read** `starter/account.json` for ten minutes. On paper: which identities can become `role:admin`, and how?
2. **Test:** `python3 judge.py Tool`
3. **Complete** `starter/chains.py`. The rules are in the comments.
4. **Run:** `python3 starter/chains.py`. Did you find all ways on paper?
5. **Repair** `starter/account.json` with the smallest changes: `python3 judge.py Account`. The daily work of everybody must continue.
6. **Compare** with `solution/`.

**Think**

- `role:api` was not able to become administrator, and still had something to repair. Why?
- Your program knows three kinds of steps. The real cloud has many more. Which ones do you know from the lesson? What does this mean for the sentence "the tool found nothing"?

In real accounts, teams use free tools for this, for example [Prowler](https://github.com/prowler-cloud/prowler) or [Cloudsplaining](https://github.com/salesforce/cloudsplaining). Run them only against accounts that belong to you, or where you have permission.

**Portfolio:** the program with its tests, and `findings/ex37.md` with a picture of the chains before and after.
