# 0002: A new customer is a settings file, not a code branch

**Date:** 2026-12-24 **Status:** accepted

## Problem

Each customer names the same fields differently. The quickest way to handle that is a copy of the code per customer. With
the fifth customer, every bug fix has to be made five times.

## Decision

`configs/tenants/<name>.json` holds the field names and the name of the secret. The code is the same for everybody.

## Other options

- **A small Python adapter per customer.** Needed when the logic differs, not only the names. We will add one the first
  time a customer needs it.
- **Settings in the database.** Allows changes without a release, but the change is then not reviewed or tested.

## Price

A new customer needs a pull request and a release. The format is limited to renaming, on purpose.
