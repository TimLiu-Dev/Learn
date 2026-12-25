# Threat model: SplitSafe

Author: model answer  Date: 2026-12-24  Version: 1

One good answer. Yours will differ. Compare which flows and letters you covered, and how concrete your checks are.

## 1. What are we working on?

SplitSafe is an app for sharing bills. Users log in with email and password and get a token. They add receipts with a photo to a group. All members of the group can see them. "Settle up" tells a payment company to move money between two members, and the company reports the result back.

```mermaid
flowchart LR
  subgraph internet
    app[Android app]
  end
  subgraph splitsafe
    api((API)) -- "4 queries" --> db[(Database)]
    api -- "5 files" --> photos[(Photo store)]
  end
  subgraph payment company
    pay[Payment service]
  end
  app -- "1 login" --> api
  app -- "2 receipts, photos" --> api
  app -- "3 settle up" --> api
  api -- "6 payment order" --> pay
  pay -- "7 result (webhook)" --> api
```

| Flow | From | To | Data | Boundary |
|---|---|---|---|---|
| 1 | Android app | API | email, password, then a token | yes |
| 2 | Android app | API | receipts and photos | yes |
| 3 | Android app | API | who pays which debt | yes |
| 4 | API | Database | queries | no |
| 5 | API | Photo store | files | no |
| 6 | API | Payment service | payment order | yes |
| 7 | Payment service | API | result of a payment | yes |

What do we protect?

- Money: nobody pays twice, too little, or from someone else's account.
- Receipts: they show health, travel and habits.
- Accounts: a stolen account gives access to both.

Assumptions:

- The payment company stores bank details. SplitSafe never sees them.
- Only two administrators can reach the database, through the VPN.

## 2. What can go wrong, and what do we do about it?

| ID | Flow | STRIDE | Threat | Risk | Answer | Action | Check |
|---|---|---|---|---|---|---|---|
| T1 | 1 | Spoofing | An attacker tries leaked passwords from other companies and takes over accounts | high | reduce | Limit tries per account and per address, refuse known leaked passwords, offer passkeys | Test: the 11th try in a minute gets 429, also over many accounts |
| T2 | 1 | Information disclosure | The login page says "unknown email", so strangers learn who uses SplitSafe | medium | reduce | Same message and similar timing for both cases | Test: replies for unknown and known emails are equal |
| T3 | 2 | Information disclosure | A user changes the receipt ID and reads receipts of other groups | high | reduce | Every query includes the caller's groups, in one central place | Test: a stranger gets 404 for every endpoint with an ID |
| T4 | 2 | Tampering | Someone uploads a program or a page with a script instead of a photo, and it runs when support opens it | high | reduce | Check the real file type, make a new image from it, serve it from a separate domain | Test: an HTML file named photo.jpg is refused |
| T5 | 2 | Denial of service | One user uploads huge or endless files, and storage costs explode | medium | reduce | 10 MB for each file, 200 files for each user and day | Test: a file of 11 MB gets 413 |
| T6 | 3 | Tampering | A user changes the amount or the payer in the request | high | remove | The app sends only the debt ID. The server looks up the rest | Test: extra fields in the request change nothing |
| T7 | 3 | Tampering | A bad connection sends "settle up" twice, and Ana pays twice | high | reduce | One idempotency key for each payment, unique in the database | Test: two equal requests at the same time create one order |
| T8 | 7 | Spoofing | An attacker sends a false "payment successful" message to the API | high | reduce | Check the company's signature and age of each message, then ask their API for the state | Test: messages without a valid signature get 401 and change nothing |
| T9 | 6 | Repudiation | Ben says that he never ordered a payment, and nobody can show what happened | medium | reduce | Log who ordered what and when, in a log that nobody can edit | Test: a payment creates one log entry with user, debt and time, without the token |
| T10 | 4 | Elevation of privilege | A text in the search box changes the SQL query and returns all receipts | high | reduce | Only queries with parameters, checked by a rule in the build | Test: a search for a single quote gives no error and no foreign data |
| T11 | 5 | Information disclosure | A photo address is public and guessable, so photos leak without the app | high | reduce | Private store, links that work for 5 minutes, only after the check of T3 | Test: the address without a valid link gives 403 |
| T12 | 2 | Information disclosure | A member takes screenshots of receipts and shows them to others | low | accept | Members may see this data. A photo of a screen cannot be prevented | Look at it again if users complain |

Accepted risks (ID, reason, accepted by, look again on):

- T12: members are allowed to see the data. Accepted by the head of product, look again on 2027-06-30.

## 3. Did we do a good job?

Not covered: the support tool, backups, the build pipeline, the phone itself (lost or infected). The payment part should be read by somebody who knows the payment company. Update the model when a new flow or a new kind of data is added, and at the latest when the AI assistant arrives.
