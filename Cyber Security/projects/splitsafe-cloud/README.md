# Cloud project: SplitSafe in production

The guide with all stages is [Lesson 42](../../lessons/0042-cloud-project.html). This page is only for looking things up.

| Path | What it is |
|---|---|
| `starter/world/` | The deployment: `cluster.json` (Kubernetes), `cloud.json` (roles, buckets, network), and `needs.json` (the design, do not change it) |
| `starter/guard.py` | Your work: what can each service reach, and is it exactly what it needs? |
| `starter/watch.py` | Your work: which account does something that the design does not know? |
| `audit.jsonl` | One day of the audit log after the repair |
| `judge.py`, `judge_world/` | The checks. `judge_world` is the repaired world, so it is a spoiler, like `solution/` |

```
python3 judge.py starter Reach      # only one part: Reach, Guard, World, Changes, Watch
python3 judge.py                    # everything
python3 starter/guard.py            # the state of your world
python3 starter/watch.py            # the alerts
```

You need only Python 3, no cloud account and no cluster. The files are simplified. The guard knows the steps from Lessons 37 to 39, and not all steps that exist. No real deployment was tested with it. All names, numbers and addresses are invented.
