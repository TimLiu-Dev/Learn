# Model review: connect your bank

One possible answer. Yours may set other priorities, if it gives reasons.

**Purpose.** Suggestions for shared expenses. For this, we need date, amount and name of the shop, for one account that Ana chooses, for the last 30 days. We do not need all accounts, account numbers or years of history.

## Must, before the release

- **R1.** The login at the bank opens in a Custom Tab, never in a WebView of the app. (Step 1: in a WebView, our app could read the bank password. Users must not learn to accept this.)
- **R2.** The address back to the app contains a code that works once, for at most 60 seconds, and only together with PKCE. The token never passes through an address or the app: the API exchanges the code. (Steps 2 and 3: other apps can register `splitsafe://`. Use a verified App Link.)
- **R3.** Bank tokens are encrypted with a key outside of the database. A copy of the database contains no usable token. (Step 3. "Later" is too late, because the tokens would already be in all backups.)
- **R4.** Ana can end the connection in the app. After that, the token is withdrawn at BankLink within one minute, and all her transactions that were not shared are deleted. (Moved from "Later".)
- **R5.** `POST /bank/events` accepts only messages with a valid signature, not older than five minutes, and each message once. (Step 7: otherwise, anyone can end connections.)
- **R6.** When an account is deleted, tokens, transactions and copies at the AI service are deleted within 30 days. A test proves it. ("Deleting" forgets the table `transactions`.)

## Should, soon

- **S1.** Only one chosen account, 30 days back, without the account number of the other side.
- **S2.** The category comes from a list on our own server. If the AI service stays: only the name of the shop, no person, no amount, after a check by the data protection officer, and with the consent of Ana. Texts of transactions contain health, religion and politics. The answer of the service is chosen from a fixed list.
- **S3.** Support sees transactions only with Ana's permission for a limited time, and every look is logged.
- **S4.** The job has its own identity. It can read tokens and write transactions, and nothing else.
- **S5.** After five errors, the job waits longer each time, and stops for this user after one day. Otherwise we attack our own partner.

## Questions

- What does our contract with BankLink say about a breach on their side? Who informs whom, and how fast?
- Which rules for account information services apply to us? The legal department must answer this before the start.

## Decisions

| Decision | Reason | Who | Look again |
|---|---|---|---|
| Suggestions only once per day | Fewer calls, less data in motion | Product | After 3 months |
