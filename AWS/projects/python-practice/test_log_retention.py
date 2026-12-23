"""Run with: python3 -m unittest -v   (needs no AWS account and no packages)"""

import unittest

from log_retention import apply_retention, groups_without_retention


class FakeLogs:
    """Stands in for boto3.client("logs"): two pages of results and a record of every change."""

    def __init__(self):
        self.changes = []
        self.pages = [
            {"logGroups": [{"logGroupName": "/a"}, {"logGroupName": "/b", "retentionInDays": 7}]},
            {"logGroups": []},
            {"logGroups": [{"logGroupName": "/c"}]},
        ]

    def describe_log_groups(self, **kwargs):
        raise AssertionError("This returns only the first page. Use a paginator.")

    def get_paginator(self, operation):
        assert operation == "describe_log_groups"
        return self

    def paginate(self, **kwargs):
        return iter(self.pages)

    def put_retention_policy(self, logGroupName, retentionInDays):
        self.changes.append((logGroupName, retentionInDays))


class LogRetentionTest(unittest.TestCase):
    def setUp(self):
        self.logs = FakeLogs()

    def test_finds_groups_on_every_page(self):
        self.assertEqual(list(groups_without_retention(self.logs)), ["/a", "/c"])

    def test_finding_changes_nothing(self):
        list(groups_without_retention(self.logs))
        self.assertEqual(self.logs.changes, [])

    def test_apply_sets_retention_on_each_group(self):
        apply_retention(self.logs, ["/a", "/c"], 30, dry_run=False)
        self.assertEqual(self.logs.changes, [("/a", 30), ("/c", 30)])

    def test_dry_run_changes_nothing_but_reports_names(self):
        self.assertEqual(apply_retention(self.logs, ["/a", "/c"], 30, dry_run=True), ["/a", "/c"])
        self.assertEqual(self.logs.changes, [])

    def test_accepts_a_generator(self):
        names = groups_without_retention(self.logs)
        self.assertEqual(apply_retention(self.logs, names, 14, dry_run=False), ["/a", "/c"])


if __name__ == "__main__":
    unittest.main()
