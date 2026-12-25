# ex20: the gatekeeper (Lesson 20)

Run the commands in the `practice` folder.

1. **Read** `ex20/starter/src/main/kotlin/ex20/Gatekeeper.kt`. For each function, write down one input that leads to a wrong place or a crash.
2. **Run:** `./gradlew :ex20:starter:test`
3. **Repair** the gatekeeper until all tests pass.
4. **Add one test of your own** with an input that the judge forgot.
5. **Compare** with `ex20/solution/`.

**In your own app.** Search for `getParcelableExtra`, `getStringExtra("url")`, `loadUrl`, `addJavascriptInterface` and `PendingIntent`. For each place, answer: who can send this value?

You can test links of your own app on an emulator:

```
adb shell am start -W -a android.intent.action.VIEW -d "https://your-domain/join?group=7" your.package.name
```

**Questions for your notes**

- `AskToJoin` only leads to a question. What must the server check when the user taps "Join"?
- Why does the solution refuse a link with two groups, instead of taking the first?

**Portfolio:** `findings/ex20.md`, one finding for the join link ([MASWE-0029](https://mas.owasp.org/MASWE/MASVS-PLATFORM/MASWE-0029/)), and the gatekeeper with its tests.
