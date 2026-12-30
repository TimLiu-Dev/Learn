# Decision 0004: one repository

Status: accepted
Date: 2025-09-02

## Decision

All services live in one repository.

## Reason

A change that touches two services was two reviews before. Now it is one.

Two people of the team are on call. They change every Monday at ten. The test environment has a copy of the schema, but only invented data. In a normal week the service answers about 728 requests per second in the evening.
