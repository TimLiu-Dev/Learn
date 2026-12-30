# Decision: save offline first

Date: 2026-10-05
Status: accepted

## Problem
Users lose text when the network is slow, because the app waits for the server.

## Decision
Save every change in Room first. A worker sends it to the server later.

## Consequences
Two phones can change the same note. We need a rule for conflicts.
