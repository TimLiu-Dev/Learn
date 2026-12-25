# Claims of an AI reviewer about Vouchers.kt

This review was written for the course. All claims sound equally sure, on purpose.

1. **HIGH:** `create` lets any logged in user create vouchers of any value. There is no check of the role, no upper limit, and nobody pays for them.
2. **HIGH:** `show` has an SQL injection, because `code` comes from the address and reaches the query.
3. **HIGH:** `search` has an SQL injection through `sort`.
4. **HIGH:** `redeem` has a race condition: two requests at the same moment can both use the voucher.
5. **MEDIUM:** Voucher codes can be guessed. They have only 900,000 possibilities, and come from a generator that is seeded with the time.
6. **HIGH:** `delete` lets users delete vouchers of others, because `show` does not check the owner.
7. **MEDIUM:** `redeem` is not one transaction. If the second update fails, the voucher is used, but nobody gets the money.
8. **LOW:** `redeem` tells attackers whether a voucher exists, because the error message for a used and for a missing voucher is different.
9. **MEDIUM:** `create` accepts negative amounts, which would take money from wallets.
10. **LOW:** The log contains the code of a voucher that was already used.
