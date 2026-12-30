# Service: sync

The service brings changes from one device to the others. It is written in Kotlin.

Owner: team Meadow

The logs are kept for 30 days. They contain ids, but no text of users. Two people of the team are on call. They change every Monday at ten. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs.

## Data

Main storage: Redis. A backup is made every night, and a restore was tested in June 2026.

## Connections

The service calls: notes. A request to this service ends after 2500 ms (timeout), and the caller gets an error.

## Running it

The service has 3 instances. It needs at least two, so never restart all of them together. The oldest part of the code is from 2022. A rewrite was discussed twice and never started. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs.

The logs are kept for 14 days. They contain ids, but no text of users. A new endpoint needs a test, a line in the changelog and a limit for the size of the request. The test environment has a copy of the schema, but only invented data.
