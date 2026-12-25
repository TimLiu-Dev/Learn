# 0001: Check permissions inside the search, not after it

**Date:** 2026-12-24 **Status:** accepted

## Problem

A search returns the 20 best chunks. If permissions are checked afterwards and all 20 are forbidden, the person sees "no
answer", although a readable chunk was number 21. The number of removed results also tells them that secret documents
about their question exist.

## Decision

Each chunk stores who may read it (`allowed_principals`). Both searches filter on it before their `LIMIT`. Row-level
security separates tenants a second time, below the application.

## Other options

- **Ask a permission service (OpenFGA) for every result.** Always up to date, and right for nested folders that change
  often. It adds a network call per search and a service to run. Our two customers have flat groups.
- **One index per group.** Fast, but a document with three groups is stored three times.

## Price

When the permissions of a document change, its chunks must be updated, so there is a delay between the change in the
customer's system and in ours. We would move to OpenFGA when a customer needs nested permissions, or when that delay is
too long for them.
