# Project 3: SplitSafe security pipeline

The guide with all stages is [Lesson 32](../../lessons/0032-project-3-security-pipeline.html). This page is only for looking things up.

| Path | What it is |
|---|---|
| `app/` | A small part of the invented product, with problems in code, libraries and settings. It is only read, never started |
| `starter/` | Your work: `gate.py`, `rules.yml`, `triage.json`, `security.yml` |
| `rule-tests/` | Examples for your rules. `known` is for working, `unseen` for the honest measurement |
| `scan.sh` | Runs Semgrep, OSV-Scanner and gitleaks, and writes `results/` |
| `recorded/` | Results of a real scan of `app/` with the first rules, from December 2026, if you do not want to install all scanners |
| `judge.py`, `measure.py` | The checks |
| `solution/` | One possible solution, with a repaired `solution/app`. Look at it at the end |

```
python3 judge.py                    # everything that is still open
python3 judge.py starter Gate       # only one part: Gate, Triage, Workflow or Rules
python3 measure.py starter known    # precision and recall of your rules, needs Semgrep
python3 starter/gate.py recorded    # the gate with recorded results
sh scan.sh && python3 starter/gate.py results
```

You need Python 3. For your own scans: [Semgrep](https://semgrep.dev/docs/getting-started/cli), [OSV-Scanner](https://google.github.io/osv-scanner/installation/) and [gitleaks](https://github.com/gitleaks/gitleaks#getting-started). On a Mac: `brew install semgrep osv-scanner gitleaks`.

**What was tested:** all commands above on a Mac with Semgrep 1.190.0, OSV-Scanner 2.8.1 and gitleaks 8.30.1. The workflow file was checked for its syntax and by the judge, but it has not run on GitHub yet. You will do this in stage 5.

All keys, names and addresses are invented.
