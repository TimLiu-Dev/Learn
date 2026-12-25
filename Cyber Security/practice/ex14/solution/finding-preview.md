# Users can make the server open internal addresses

## Severity
High, 8.4
CVSS:4.0/AV:N/AC:L/AT:N/PR:L/UI:N/VC:H/VI:N/VA:N/SC:H/SI:H/SA:N

The values for other systems assume that the server can reach a service that gives out cloud keys. If the network prevents this, the score is lower.

## Impact
Anyone with an account can use the link preview to read pages that only our own servers should see. This can include keys for our cloud account, and with them the data of all customers.

## Steps
1. Use the function preview from exercise 11 with the test network of the judge.
2. Ask for a preview of https://inside.example/, a name that belongs to the internal address 10.0.0.5.
3. The reply contains the text of the internal page. Expected: the request is refused.

## Cause
Imports.kt, function preview: only two spellings of local addresses are refused. The address behind the name is never checked, and redirects are followed without a check.

## Fix
Allow https only, resolve the name once, refuse unless all addresses are public, connect to the checked address, and repeat this for each of at most three redirects. In addition, give this service no route to internal systems.

## Retest
All internal addresses of the judge are refused, also through redirects. The preview of a normal shop still works.
