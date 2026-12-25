# ex27: a leaked key, and a pipeline check (Lesson 27)

Work in `practice/ex27`. You need Git and Python 3. All keys are invented.

## Part 1: the leak

1. `sh make-repo.sh` builds a repository in `work/`.
2. **Look at the current files.** Do you see a secret? Now search the history:

```
cd work
git log --oneline
git log -p | grep -n -E "demo_live_|password"
git log -S "demo_live_" --oneline      # commits that added or removed this text
```

3. There are **two** secrets. For each one: in which commit did it appear, and in which did it disappear?
4. **The first hour.** Write a plan with times: who does what, in which order? For which of the two keys do you accept an outage?
5. Optional: install [gitleaks](https://github.com/gitleaks/gitleaks), and compare: `gitleaks git work`. Does it find both?

## Part 2: a check before each commit

In `work/`, create the file `.git/hooks/pre-commit`, and make it executable with `chmod +x`:

```
#!/bin/sh
if git diff --cached -U0 | grep -E '^\+[^+].*demo_live_[A-Za-z0-9]{8,}'; then
  echo "This looks like a payment key. The commit was stopped."
  exit 1
fi
```

Try to commit a file with an invented key. Then find out how a developer can go around this hook. This is why the same check also has to run in the pipeline.

## Part 3: a check for workflows

1. Read the four files in `workflows/`. Which are dangerous, and why?
2. **Test:** `python3 judge.py`
3. **Complete** `starter/audit.py`. The comment describes the four rules.
4. **Compare** with `solution/audit.py`. Then run it on workflows of your own.

Real teams use [zizmor](https://docs.zizmor.sh/) for this. After writing your own small version, you understand its messages much better.

**Portfolio:** the audit tool with its tests, and `findings/ex27.md` with your plan for the first hour.
