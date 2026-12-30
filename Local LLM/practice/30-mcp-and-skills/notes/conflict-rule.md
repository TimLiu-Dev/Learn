# Decision: the newest change wins

Date: 2026-10-19
Status: accepted

## Problem
Two phones can change the same note while both are offline.

## Decision
The change with the newest server time wins. The older text is kept for 30 days.

## Consequences
A user can lose a sentence from the screen, but support can bring it back.
