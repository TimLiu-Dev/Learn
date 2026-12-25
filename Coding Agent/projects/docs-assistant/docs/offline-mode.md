---
title: Offline mode
updated: 2026-09-30
groups: all
status: current
---

## What works offline
Users can read synchronised orders and write drafts. They cannot pay or change their address.

## Storage
Drafts are stored in the local database and kept for 30 days. After that they are deleted without a message.

## Conflicts
When the same draft was changed on two devices, the server keeps the version with the newer server time and stores the other one as a copy. The user sees both.
