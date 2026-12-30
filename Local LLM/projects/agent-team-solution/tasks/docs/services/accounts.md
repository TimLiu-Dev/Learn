# Service: accounts

The service keeps users, sign-in and sessions. It is written in Kotlin.

Owner: team Harbor

The service has 3 instances. It needs at least two, so never restart all of them together. A new endpoint needs a test, a line in the changelog and a limit for the size of the request. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs.

## Data

Main storage: Postgres. A backup is made every night, and a restore was tested in June 2026.

## Connections

The service calls: mail. A request to this service ends after 800 ms (timeout), and the caller gets an error.

## Running it

The logs are kept for 45 days. They contain ids, but no text of users. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs. In a normal week the service answers about 276 requests per second in the evening.

A new endpoint needs a test, a line in the changelog and a limit for the size of the request. The oldest part of the code is from 2022. A rewrite was discussed twice and never started. A deployment goes to one server first. After ten quiet minutes it goes to the others.
