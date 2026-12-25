# ex01: broken access control (Lesson 1)

**Policy:** a user may list, read and delete only their own receipts. Everything else gets 404. Without a login: 401.

The API has **two** access control bugs. The lesson shows you the first one.

Run every command in the `practice` folder.

1. **Start the server** in one terminal:

   ```sh
   ./gradlew :ex01:starter:run
   ```

2. **Attack it** from a second terminal. You are Ana:

   ```sh
   curl -i -H "Authorization: Bearer token-ana" http://127.0.0.1:8099/receipts
   curl -i -H "Authorization: Bearer token-ana" http://127.0.0.1:8099/receipts/1002
   ```

3. **Find the second bug.** Read `ex01/starter/src/main/kotlin/ex01/ReceiptApi.kt` and ask at every endpoint: where does the caller's identity come from? Prove the bug with `curl` before you fix anything. Do not open `ex01/judge/` yet, it gives the answer away. In zsh, put URLs that contain `?` in quotes.

4. **Write your tests** in `ex01/starter/src/test/kotlin/ex01/MyAccessTest.kt`. Run them and see them fail:

   ```sh
   ./gradlew :ex01:starter:test
   ```

5. **Fix `ReceiptApi.kt`** until your tests and the judge are green.

6. **Write two findings** in `findings/ex01.md`, in the format of section 7 of the lesson: title, severity, class, impact, steps, cause, fix.

7. **Compare** with `ex01/solution/`, then ask your AI teacher to review your findings.

Finished early? Restart the server with your fix and repeat your `curl` attacks. A real tester always does this "retest" before closing a finding.
