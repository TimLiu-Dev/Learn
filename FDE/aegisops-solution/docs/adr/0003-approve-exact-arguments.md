# 0003: A person approves exact arguments, and paying uses the stored copy

**Date:** 2026-12-24 **Status:** accepted

## Problem

An agent may ask for a refund. If the approval only says "refund for order A-1", the amount can change between the click
and the payment. If two approvers click at once, the money can leave twice.

## Decision

The request is stored with its exact arguments. Approving changes the status with one conditional `UPDATE` and inserts the
refund in the same transaction, from the stored arguments. `refunds.approval_id` is unique, as a last protection.

## Other options

- **Let the agent call the payment tool again after approval.** Simpler, but then the arguments come from the model again.
- **A workflow engine such as Temporal.** Right when paying means several slow calls to other systems.

## Price

The refund here is a row in our own database. A real payment provider cannot be part of our transaction. Then we need a
job that reads approved refunds and calls the provider with the approval id as the idempotency key.
