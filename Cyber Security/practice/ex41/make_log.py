"""Creates audit.jsonl: two days of an invented cloud account. Always the same content."""
import json
import random
from datetime import datetime, timedelta, timezone
from pathlib import Path

rnd = random.Random(41)
start = datetime(2027, 1, 18, tzinfo=timezone.utc)
events = []


def add(when, who, name, ip, target=None, error=None):
    event = {"eventTime": when.strftime("%Y-%m-%dT%H:%M:%SZ"), "user": who, "eventName": name, "sourceIPAddress": ip}
    if target:
        event["target"] = target
    if error:
        event["errorCode"] = error
    events.append(event)


HOME = {"ci-deploy": ["192.0.2.10", "192.0.2.11"], "api": ["10.0.1.5"], "sam": ["198.51.100.7"], "tom": ["198.51.100.8"], "backup-admin": ["10.0.9.2"]}
WORK = {"ci-deploy": ["PutObject", "UpdateFunctionCode", "DescribeInstances"], "api": ["GetObject", "PutObject"], "sam": ["ListUsers", "DescribeInstances", "GetObject"], "tom": ["DescribeInstances", "ListBuckets"], "backup-admin": ["CreateSnapshot", "ListBuckets"]}
for _ in range(1500):
    who = rnd.choices(list(HOME), [5, 9, 2, 2, 1])[0]
    add(start + timedelta(seconds=rnd.uniform(0, 172800)), who, rnd.choice(WORK[who]), rnd.choice(HOME[who]), error="AccessDenied" if who in ("sam", "tom") and rnd.random() < 0.08 else None)

t = start + timedelta(days=1, hours=2, minutes=14)
BAD = "203.0.113.50"
steps = [(0, "ci-deploy", "GetCallerIdentity"), (9, "ci-deploy", "ListUsers"), *[(20 + n * 4, "ci-deploy", x, None, "AccessDenied") for n, x in enumerate(["ListBuckets", "ListRoles", "GetSecretValue", "DescribeDBInstances", "ListKeys", "GetAccountSummary"])],
         (70, "ci-deploy", "AssumeRole", "admin", "AccessDenied"), (95, "ci-deploy", "CreateAccessKey", "backup-admin"), (150, "backup-admin", "GetCallerIdentity"), (170, "backup-admin", "StopLogging"),
         (200, "backup-admin", "GetSecretValue", "db-password"), (240, "backup-admin", "CreateUser", "monitoring-svc"), (250, "backup-admin", "CreateAccessKey", "monitoring-svc"),
         *[(300 + n, "backup-admin", "GetObject") for n in range(120)], (460, "backup-admin", "ModifySnapshotAttribute", "db-sunday"), (4000, "monitoring-svc", "ListBuckets"), (4100, "monitoring-svc", "GetObject")]
for seconds, who, name, *rest in steps:
    add(t + timedelta(seconds=seconds), who, name, BAD if seconds < 3000 else "203.0.113.88", *rest)
events.sort(key=lambda e: e["eventTime"])
(Path(__file__).parent / "audit.jsonl").write_text("".join(json.dumps(e) + "\n" for e in events))
print(len(events), "lines")
