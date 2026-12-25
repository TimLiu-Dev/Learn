# ex12: a wallet under pressure (Lesson 12)

`ex12/starter/src/main/kotlin/ex12/Wallet.kt` handles vouchers, payments and bills on a real database. Run the commands in the `practice` folder.

1. **Read and predict.** For each function, write down one situation in which valid requests lead to a wrong result.
2. **Run:** `./gradlew :ex12:starter:test`. The judge uses 20 threads at the same moment.
3. **Repair** `Wallet.kt`. Rules:
   - No `synchronized`, no locks in Kotlin. SplitSafe runs on several servers. The decision must happen in the database.
   - One payment is one transaction.
   - The table `payments` already has a unique index over sender and key. Use it.
4. **Run the judge five times.** Race conditions love to hide. `./gradlew :ex12:starter:test --rerun`
5. **Compare** with `ex12/solution/`.

**Questions for your notes**

- In the solution, the insert into `payments` comes *before* the money moves. What happens with the second of two equal requests, step by step?
- The limit is checked per payment. How would an attacker get past a limit that is meant per day?

**Portfolio:** `findings/ex12.md`, one finding for the voucher. Class: [CWE-362](https://cwe.mitre.org/data/definitions/362.html). Describe the steps so that a developer can repeat them with a tool of their choice.
