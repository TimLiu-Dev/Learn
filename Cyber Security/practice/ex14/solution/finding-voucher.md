# A user can redeem one voucher several times

## Severity
Low, 2.3
CVSS:4.0/AV:N/AC:L/AT:P/PR:L/UI:N/VC:N/VI:L/VA:N/SC:N/SI:N/SA:N

We still suggest a fix before the next campaign, because each new account can repeat it.

## Impact
A customer with a normal account receives the value of a voucher more than once. SplitSafe pays the difference. In our test, a voucher for 20 euros paid out several times.

## Steps
1. Use the wallet from exercise 12 with a new test database. Ana has 100 euros, and the voucher SUMMER20 is unused.
2. Run the judge test "redeem a voucher 20 times at once".
3. Ana's balance is higher than 120 euros. Expected: exactly 120 euros.

## Cause
Wallet.kt, function redeem: reading the voucher and marking it as used are two separate transactions. Requests in between see an unused voucher.

## Fix
Mark the voucher in one statement with the condition "used_by IS NULL", and pay out in the same transaction only if one row was changed.

## Retest
Of 20 requests at the same moment, exactly one succeeds, and Ana has 120 euros. A single honest request still works.
