---
title: Release process
updated: 2026-09-14
groups: all
status: current
---

## Schedule
The mobile team releases every second Tuesday. The release branch is cut on the Thursday before. After the cut, only fixes for release blockers may enter the branch.

## Staged rollout
A release starts at 5 percent of users. After 24 hours without a blocker it goes to 25 percent, and after another 48 hours to everyone. The release captain decides each step.

## Stopping a rollout
Stop the rollout when the crash-free rate falls below 99.5 percent, or when support reports more than ten tickets about the same new problem. The release captain stops it in the Play Console and writes a message in the channel #release.

## Release captain
The role rotates every release. The plan for the current quarter is in the team calendar. The captain does not need to be a senior developer.
