# Decision 0005: no tracking

Status: accepted
Date: 2025-11-20

## Decision

The app sends no data to advertising companies. We count only crashes and the version of the app.

## Reason

This was discussed for a long time. The income would be small, and the loss of trust large.

In a normal week the service answers about 784 requests per second in the evening. A new endpoint needs a test, a line in the changelog and a limit for the size of the request. Two people of the team are on call. They change every Monday at ten.
