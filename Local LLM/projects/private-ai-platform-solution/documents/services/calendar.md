# Service: calendar

The service shows notes with a date in a calendar. It is written in Go.

Owner: team Lantern

In a normal week the service answers about 250 requests per second in the evening. The oldest part of the code is from 2022. A rewrite was discussed twice and never started. A new endpoint needs a test, a line in the changelog and a limit for the size of the request.

## Data

Main storage: Postgres. A backup is made every night, and a restore was tested in June 2026.

## Connections

The service calls: mail. A request to this service ends after 1500 ms (timeout), and the caller gets an error.

## Running it

The logs are kept for 30 days. They contain ids, but no text of users. The service has 3 instances. It needs at least two, so never restart all of them together. The oldest part of the code is from 2022. A rewrite was discussed twice and never started.

A new endpoint needs a test, a line in the changelog and a limit for the size of the request. The service has 5 instances. It needs at least two, so never restart all of them together. In a normal week the service answers about 610 requests per second in the evening.
