# Service: export

The service makes PDF and ZIP files from many notes. It is written in Python.

Owner: team Lantern

A deployment goes to one server first. After ten quiet minutes it goes to the others. Two people of the team are on call. They change every Monday at ten. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs.

## Data

Main storage: S3. A backup is made every night, and a restore was tested in May 2026.

## Connections

The service calls: files. A request to this service ends after 15000 ms (timeout), and the caller gets an error.

## Running it

The oldest part of the code is from 2022. A rewrite was discussed twice and never started. A new endpoint needs a test, a line in the changelog and a limit for the size of the request. The test environment has a copy of the schema, but only invented data.

The logs are kept for 30 days. They contain ids, but no text of users. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs. Two people of the team are on call. They change every Monday at ten.
