# ex04: repair the vault (Lesson 4)

`ex04/starter/src/main/kotlin/ex04/Vault.kt` holds all cryptography of the SplitSafe server. It works, and every part of it is weak. Run the commands in the `practice` folder.

1. **Review first.** Read `Vault.kt` with the five questions of section 6 of the lesson. Write down each problem and what an attacker could do with it, before you look at the judge.
2. **See the attacks work:** `./gradlew :ex04:starter:test`
3. **Repair one function at a time.** Keep the names and parameters. Use only what Java has built in:
   - `Cipher.getInstance("AES/GCM/NoPadding")`
   - `SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")` with 600,000 rounds. In a real project, prefer Argon2id from a library. PBKDF2 is used here because it needs no library.
   - `SecureRandom`, `Mac.getInstance("HmacSHA256")`, and `MessageDigest.isEqual` for comparing
4. **Compare** with `ex04/solution/`. It makes two separate keys from the master key. Why is that better than one key for both jobs?

**Portfolio:** write `findings/ex04.md` with your review from step 1 as a table: place, problem, what an attacker gains, fix.

**Think further:** existing users have old SHA-256 hashes. You cannot turn these back into passwords. How do you move everyone to the new format without a password reset for all? (Look for "upgrading legacy hashes" in the [OWASP cheat sheet](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html).)
