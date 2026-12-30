# Decision 0001: kotlin for new services

Status: accepted
Date: 2025-03-10

## Decision

New services are written in Kotlin, except where a team has a good reason. Go and Python stay allowed for existing services.

## Reason

We compared three languages with a small prototype. All were fast enough. Most of our people know Kotlin from the Android app.

The service has 2 instances. It needs at least two, so never restart all of them together. If the service is slow, look at the number of open connections. The limit is 235. The test environment has a copy of the schema, but only invented data.
