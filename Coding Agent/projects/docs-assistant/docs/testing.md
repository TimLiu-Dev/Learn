---
title: Testing guide
updated: 2026-06-11
groups: all
status: current
---

## What we expect
New logic needs unit tests. A new screen needs a screenshot test in light and dark mode. The checkout flow has end-to-end tests that run every night on five device types.

## Flaky tests
A test that fails twice in a week without a code change is moved to quarantine. Its owner has ten working days to repair or delete it.

## Test data
Use the generator in the module testkit. Real customer data is never allowed in tests.
