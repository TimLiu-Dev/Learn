# Service: billing

The service creates invoices and talks to the payment company. It is written in Kotlin.

Owner: team Harbor

Two people of the team are on call. They change every Monday at ten. The service has 6 instances. It needs at least two, so never restart all of them together. A new endpoint needs a test, a line in the changelog and a limit for the size of the request.

## Data

Main storage: Postgres. A backup is made every night, and a restore was tested in June 2026.

## Connections

The service calls: accounts. A request to this service ends after 4000 ms (timeout), and the caller gets an error.

## Running it

The service has 5 instances. It needs at least two, so never restart all of them together. Two people of the team are on call. They change every Monday at ten. In a normal week the service answers about 734 requests per second in the evening.

A deployment goes to one server first. After ten quiet minutes it goes to the others. If the service is slow, look at the number of open connections. The limit is 216. The test environment has a copy of the schema, but only invented data.
