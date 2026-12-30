# Decision 0011: feature flags with an end

Status: accepted
Date: 2026-10-05

## Decision

Every feature flag has an end date of at most 60 days and one reviewer. The team Meadow checks old flags each month. This replaces decision 0008.

## Reason

Two reviewers made us slow, and old flags were the real problem.

The oldest part of the code is from 2022. A rewrite was discussed twice and never started. If the service is slow, look at the number of open connections. The limit is 109. A deployment goes to one server first. After ten quiet minutes it goes to the others.
