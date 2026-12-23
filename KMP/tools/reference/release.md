title: Release and operate
---
## Every release

1. Raise `versionCode` and `CURRENT_PROJECT_VERSION` from the CI run number.
2. Run all tests on both platforms.
3. Install the **release** build and walk through the main task.
4. Update from the previous version, with data in it.
5. Upload `mapping.txt` and the dSYM files to the crash tool.
6. Check the privacy answers in both stores if a library was added.
7. Start small. Look at the signals before each step.

## Signals and limits

| Signal | Stop when |
|---|---|
| crash-free sessions | the new group is 0.2 points below the old one |
| sync finished within 24 hours | below 99.5% |
| cold start, slowest 5% | more than 20% slower than before |
| reports from users | the same new problem three times |

These are starting points. Agree on your own before the release.

## Something is wrong

1. **Stop the damage:** flag off, rollout halted.
2. **Tell people:** what is broken, for whom, when you will write again.
3. **Find the cause.** Not before step 1.
4. **Fix it with a test** that failed first.
5. **Look back** without blame: timeline, cause, why nobody noticed, what will catch it.

## Secrets

- Never in Git: keystores, passwords, `.p8`, `.p12`, service account files.
- CI passes them in as environment variables.
- Anything inside the app is public, API keys too.
