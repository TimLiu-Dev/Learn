# Decision 0008: feature flags

Status: replaced by 0011
Date: 2026-06-15

## Decision

Every feature flag needs two reviewers.

## Reason

The incident in June came from a flag that one person changed alone.

A deployment goes to one server first. After ten quiet minutes it goes to the others. If the service is slow, look at the number of open connections. The limit is 209. Two people of the team are on call. They change every Monday at ten.
