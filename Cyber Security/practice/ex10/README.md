# ex10: SplitSafe and the cat pictures (Lesson 10)

Two servers, one browser. Run the commands in the `practice` folder.

## 1. Be the victim

1. `./gradlew :ex10:starter:run` (stop with Ctrl+C)
2. Open http://127.0.0.1:8099 and log in as `ana` with `ana-demo`.
3. In the same browser, open http://localhost:8098. For the browser, `localhost` and `127.0.0.1` are two different websites, so this is a real attack across sites.
4. Read what the attacker's page learned about Ana. Click the button. Go back to SplitSafe and look at the balance.
5. Write a comment that opens `alert(1)` for everyone, without a script tag.

(Tested with Chrome. Other browsers block some cookies between sites by default. Then step 4 fails, although SplitSafe is still weak.)

Open the developer tools, tab **Network**, and look at the headers `Origin`, `Cookie`, `Set-Cookie` and `Access-Control-Allow-Origin`.

## 2. Repair

`ex10/starter/src/main/kotlin/ex10/WebApp.kt` is the only file you need to change. Check with `./gradlew :ex10:starter:test`.

Repair one thing at a time, and try the attacker's page again after each step. Which single change stops the button? Which one stops the reading?

## 3. Compare

`ex10/solution/`. A real project would use a template engine and a framework with CSRF protection, instead of its own `escape` function.

**Portfolio:** `findings/ex10.md`, one finding about the stored script. Explain the impact without the words "alert box": what could the attacker really do to Ana?
