# Decision 0006: files in the background

Status: accepted
Date: 2026-04-20

## Decision

Large attachments are processed in the background. The owner of this work is the team Lantern, because it already runs the export queue.

## Reason

The incident of April showed that one slow query can stop all uploads.

The service has 4 instances. It needs at least two, so never restart all of them together. The test environment has a copy of the schema, but only invented data. The logs are kept for 45 days. They contain ids, but no text of users.
