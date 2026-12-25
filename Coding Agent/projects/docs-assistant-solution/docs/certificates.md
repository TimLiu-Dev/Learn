---
title: Certificates and pinning
updated: 2026-05-20
groups: all
status: current
---

## Pinning
The app pins the public key of the API server and one backup key. A certificate change without the backup key locks out every installed version.

## Rotation
The platform team rotates the certificate every March and September. The mobile team must ship a version with the new backup key at least 60 days before the rotation.

## Error FH-4012
The payment provider refused our client certificate. First check the expiry date with the command in the platform runbook. Only the platform team can renew it.
