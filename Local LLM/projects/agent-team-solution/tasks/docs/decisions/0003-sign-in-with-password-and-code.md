# Decision 0003: sign in with password and code

Status: replaced by 0010
Date: 2025-06-17

## Decision

People sign in with a password and a code by mail.

## Reason

Passwords alone were stolen too often.

In a normal week the service answers about 361 requests per second in the evening. The logs are kept for 30 days. They contain ids, but no text of users. The dashboard shows requests, errors and the slowest one percent. Look there first, before you read logs.
