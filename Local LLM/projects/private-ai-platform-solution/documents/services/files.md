# Service: files

The service keeps pictures and attachments. It is written in Go.

Owner: team Harbor

The test environment has a copy of the schema, but only invented data. A new endpoint needs a test, a line in the changelog and a limit for the size of the request. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs.

## Data

Main storage: S3 and Postgres. A backup is made every night, and a restore was tested in June 2026.

## Connections

The service calls: accounts. A request to this service ends after 5000 ms (timeout), and the caller gets an error.

## Running it

In a normal week the service answers about 762 requests per second in the evening. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs. The test environment has a copy of the schema, but only invented data.

A deployment goes to one server first. After ten quiet minutes it goes to the others. The logs are kept for 45 days. They contain ids, but no text of users. A new endpoint needs a test, a line in the changelog and a limit for the size of the request.
