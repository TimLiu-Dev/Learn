# Decision 0010: passkeys

Status: accepted
Date: 2026-08-18

## Decision

People sign in with a passkey. The old way with a password stays until the end of 2026 only for people who have no passkey yet. This replaces decision 0003.

## Reason

Codes by mail came late, and some people gave them to attackers.

A deployment goes to one server first. After ten quiet minutes it goes to the others. The logs are kept for 45 days. They contain ids, but no text of users. If the service is slow, look at the number of open connections. The limit is 270.
