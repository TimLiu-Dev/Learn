# Service: search

The service finds notes by words and by meaning. It is written in Go.

Owner: team Lantern

The service has 3 instances. It needs at least two, so never restart all of them together. A new endpoint needs a test, a line in the changelog and a limit for the size of the request. In a normal week the service answers about 848 requests per second in the evening.

## Data

Main storage: OpenSearch. A backup is made every night, and a restore was tested in March 2026.

## Connections

The service calls: notes. A request to this service ends after 900 ms (timeout), and the caller gets an error.

## Running it

The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs. In a normal week the service answers about 449 requests per second in the evening. The logs are kept for 30 days. They contain ids, but no text of users.

In a normal week the service answers about 865 requests per second in the evening. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs. If the service is slow, look at the number of open connections. The limit is 383.
