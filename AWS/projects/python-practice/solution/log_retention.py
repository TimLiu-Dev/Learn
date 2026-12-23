"""Find CloudWatch log groups that keep data forever, and give them a retention period."""

import argparse

DEFAULT_DAYS = 30


def groups_without_retention(logs):
    """Yield the name of every log group that has no retention set."""
    for page in logs.get_paginator("describe_log_groups").paginate():
        for group in page["logGroups"]:
            if "retentionInDays" not in group:
                yield group["logGroupName"]


def apply_retention(logs, names, days, dry_run):
    """Set retention on each group. Changes nothing on a dry run. Returns the names handled."""
    handled = []
    for name in names:
        if not dry_run:
            logs.put_retention_policy(logGroupName=name, retentionInDays=days)
        handled.append(name)
    return handled


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--days", type=int, default=DEFAULT_DAYS)
    parser.add_argument("--apply", action="store_true", help="make the change (default is a dry run)")
    args = parser.parse_args()

    import boto3

    logs = boto3.client("logs")
    handled = apply_retention(logs, groups_without_retention(logs), args.days, dry_run=not args.apply)
    for name in handled:
        print(f"{'set' if args.apply else 'would set'} {args.days} days: {name}")
    print(f"{len(handled)} log group(s)")


if __name__ == "__main__":
    main()
