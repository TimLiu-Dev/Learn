# Service: mail

The service sends mails, for example invitations and invoices. It is written in Python.

Owner: team Lantern

The logs are kept for 45 days. They contain ids, but no text of users. If the service is slow, look at the number of open connections. The limit is 54. A deployment goes to one server first. After ten quiet minutes it goes to the others.

## Data

Main storage: Redis. A backup is made every night, and a restore was tested in May 2026.

## Connections

The service calls: accounts. A request to this service ends after 3000 ms (timeout), and the caller gets an error.

## Running it

The test environment has a copy of the schema, but only invented data. A new endpoint needs a test, a line in the changelog and a limit for the size of the request. The logs are kept for 14 days. They contain ids, but no text of users.

In a normal week the service answers about 635 requests per second in the evening. The service has 5 instances. It needs at least two, so never restart all of them together. If the service is slow, look at the number of open connections. The limit is 125.
