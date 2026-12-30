# Service: sharing

The service decides who may open a shared note. It is written in Kotlin.

Owner: team Meadow

If the service is slow, look at the number of open connections. The limit is 208. The logs are kept for 14 days. They contain ids, but no text of users. A new endpoint needs a test, a line in the changelog and a limit for the size of the request.

## Data

Main storage: Postgres. A backup is made every night, and a restore was tested in March 2026.

## Connections

The service calls: accounts. A request to this service ends after 1000 ms (timeout), and the caller gets an error.

## Running it

The oldest part of the code is from 2022. A rewrite was discussed twice and never started. Two people of the team are on call. They change every Monday at ten. A deployment goes to one server first. After ten quiet minutes it goes to the others.

The oldest part of the code is from 2022. A rewrite was discussed twice and never started. Two people of the team are on call. They change every Monday at ten. A deployment goes to one server first. After ten quiet minutes it goes to the others.
