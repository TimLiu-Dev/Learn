# Service: notes

The service stores the text of all notes and their versions. It is written in Kotlin.

Owner: team Meadow

The service has 2 instances. It needs at least two, so never restart all of them together. The logs are kept for 14 days. They contain ids, but no text of users. In a normal week the service answers about 29 requests per second in the evening.

## Data

Main storage: Postgres. A backup is made every night, and a restore was tested in June 2026.

## Connections

The service calls: files. A request to this service ends after 1200 ms (timeout), and the caller gets an error.

## Running it

Two people of the team are on call. They change every Monday at ten. A deployment goes to one server first. After ten quiet minutes it goes to the others. In a normal week the service answers about 311 requests per second in the evening.

In a normal week the service answers about 641 requests per second in the evening. A deployment goes to one server first. After ten quiet minutes it goes to the others. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs.
