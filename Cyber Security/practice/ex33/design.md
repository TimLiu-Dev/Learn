# Design: connect your bank (draft)

**Goal.** Users type in their expenses by hand today. In the future, SplitSafe suggests expenses from the bank account.

**Flow**

1. Ana taps "Connect bank". The app opens the page of our partner BankLink in a WebView. Ana logs in there.
2. BankLink returns an access token to the app, in the address `splitsafe://bank?token=...`. The token is valid for 180 days and can read all accounts of Ana.
3. The app sends the token to our API. The API stores it in the table `users`, in the column `bank_token`.
4. Every night, a job loads the transactions of all users, and stores them in the table `transactions`: date, amount, text, account number of the other side.
5. The next day, Ana sees suggestions: "Restaurant Sole, 48.20. Share with Berlin trip?"
6. So that the suggestions get better, the texts of the transactions are sent to an AI service, which chooses a category.
7. BankLink calls `POST /bank/events` when a user withdraws the permission at the bank.

**Rights.** The job uses the database user of the API. Support can see the transactions, in order to help users.

**Errors.** If BankLink does not answer, the job tries again until it works.

**Deleting.** When a user deletes the account, we delete the row in `users`.

**Later.** Encryption of the token. A screen on which Ana can end the connection.
