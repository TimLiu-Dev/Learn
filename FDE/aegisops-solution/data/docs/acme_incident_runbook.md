Use this when an integration with a customer or carrier stops working.

## Severity levels

| Level | Meaning | First reply |
|---|---|---|
| SEV1 | Orders cannot be created | 15 minutes |
| SEV2 | Orders are delayed | 1 hour |
| SEV3 | Cosmetic problem | Next working day |

## Webhook signature failures

Error code WEBHOOK_REJECTED usually means the signing secret was rotated on one side only. Compare the rotation date in both systems. Never turn off signature checks to restore service.

## Late order updates

If order status is more than one hour old, check the sync watermark first. A watermark that does not move means the ERP is failing or rate limiting us.
