# Runbook

For the customer's support team, who did not build this. Every step is something they can do.

## Is it working?

- `GET /healthz` answers: the program runs.
- `GET /readyz` answers: it also reaches the database.

<!-- >>> your part: M8 - for each problem below write: what people notice, how to check, what to do, when to call you.
... 1. Orders are out of date  2. The number of quarantined events grows  3. The copilot is unavailable
... 4. A person who left the company can still sign in  5. Going back to the previous version -->

## Orders are out of date

- **Check:** `SELECT watermark_ms FROM sync_state;` twice, ten minutes apart, as the database administrator.
- **It moves:** the sync is catching up. Wait.
- **It does not move:** look for `ErpUnavailable` in the log of the sync job. The ERP is failing or limiting us. Tell its
  owner. Nothing is lost: the next run continues from the watermark.

## The number of quarantined events grows

- **Check:** `SELECT reason_code, count(*) FROM dlq_events WHERE status = 'open' GROUP BY 1;`
- **One reason grows quickly:** the customer probably renamed a field. Compare one event with
  `configs/tenants/<name>.json`. `raw_payload` contains personal data: do not paste it into a ticket.
- **After the fix:** run `replay_dlq`. Old events cannot overwrite newer orders.

## The copilot is unavailable

- Orders and approvals keep working.
- **Check:** the status page of the model provider, and the API log for `ModelFailed`.
- **AuthenticationError:** the key was rotated. Update the secret and restart.

## A person who left the company can still sign in

- **Check:** `SELECT active FROM directory_users WHERE tenant_id = '...' AND user_id = '...';`
- **True:** the customer's identity system has not told us. Set it to false now, then find out why the update is missing.
- Access ends with the next request. No restart is needed.

## Going back to the previous version

Deploy the previous image digest. Migrations only add things, so the previous version still works with the new database.

<!-- <<< end -->
