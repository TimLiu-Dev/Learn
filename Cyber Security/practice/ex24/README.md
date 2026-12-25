# ex24: a rule for your bug (Lesson 24)

Work in `practice/ex24`. Install Semgrep: `brew install semgrep`, or `pipx install semgrep` ([documentation](https://semgrep.dev/docs/getting-started/cli)). The commands here use `--metrics=off`, so nothing is sent.

1. **Read** the three files in `code/`. The real bugs are marked with `// BUG`.
2. **Measure the first rule:** `python3 measure.py starter code`. It finds every bug, and is still a bad rule. Why?
3. **Improve** `starter/rules.yml` until you have 100% for both numbers on `code`.
4. **Now the test.** Only when you are satisfied: `python3 measure.py starter unseen`. Write down both numbers *before* you change anything. These are the honest ones.
5. **Improve** the rule once more. Which bug can your rule not find, whatever you do?
6. **Compare:** `first-try/` has the rule from the beginning of the lesson, `solution/` the better one. Measure both.

After step 5, your numbers for `unseen` are no longer honest either. Do you see why? How would a team solve this in daily work?

## Your own rule

Take a mistake from your own projects, or from exercise 13. Write a rule, three examples that it must find, and three that it must leave alone. Semgrep can also test rules itself: [testing rules](https://semgrep.dev/docs/writing-rules/testing-rules).

**Portfolio:** your rule, the examples, and `findings/ex24.md` with a table of the honest numbers and two sentences about what the rule cannot see. Saying this openly makes a better impression than 100 percent.
