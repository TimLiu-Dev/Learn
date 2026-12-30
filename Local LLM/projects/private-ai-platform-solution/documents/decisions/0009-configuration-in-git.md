# Decision 0009: configuration in git

Status: accepted
Date: 2026-09-04

## Decision

Configuration is changed only by a pull request in Git, never by hand on a server.

## Reason

The longest incident of the year came from a value that somebody changed by hand.

The oldest part of the code is from 2022. A rewrite was discussed twice and never started. The service has 3 instances. It needs at least two, so never restart all of them together. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs.
