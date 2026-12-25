# ex06: three doors to an account (Lesson 6)

`ex06/starter/src/main/kotlin/ex06/AccountService.kt` works for honest users. Attackers like it too. Run the commands in the `practice` folder.

1. **Review first.** Read the file and list the weaknesses per door: login, session, reset. There are at least ten.
2. **See the attacks:** `./gradlew :ex06:starter:test`
3. **Repair one attack at a time.** Do not change the interfaces, the parameters or the result types. Suggested values:

   | Setting | Value |
   |---|---|
   | Failures per account | 5 in 15 minutes |
   | Failures per address | 20 in 15 minutes |
   | Session without use | 30 minutes |
   | Session at most | 12 hours |
   | Second step after the password | 5 minutes, 5 tries |
   | Reset token | 15 minutes, once |

4. **Compare** with `ex06/solution/`. One thing the judge cannot see: does your code save the reset token itself, or only its hash?

**Think further**

- An attacker sends five wrong passwords for Ana every 15 minutes. Can she still log in? What would you add, so that she can?
- The maps live in memory. What happens to the limits when three servers run at the same time?

**Portfolio:** `findings/ex06.md` with your list from step 1, ranked, each with the ASVS number (chapters [6](https://github.com/OWASP/ASVS/blob/v5.0.0/5.0/en/0x15-V6-Authentication.md) and [7](https://github.com/OWASP/ASVS/blob/v5.0.0/5.0/en/0x16-V7-Session-Management.md)).
