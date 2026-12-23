title: Move a live app to shared code
win: replace old code step by step while users keep working.
minutes: 45
read: Make your Android application work on iOS | https://kotlinlang.org/docs/multiplatform/multiplatform-integrate-in-existing-app.html
also: [Strangler fig application](https://martinfowler.com/bliki/StranglerFigApplication.html) by Martin Fowler
also: [KMP case studies](https://kotlinlang.org/case-studies/?type=multiplatform)
---
Most senior KMP jobs are not new projects. There are two apps, both make money, and they disagree with each other in small ways. Your job is to join them without anyone noticing.

## Choose the first piece carefully

The first piece decides whether there is a second. Look for something that is:

- **painful twice**: bugs are fixed on one phone and forgotten on the other
- **free of UI**: rules, calculations, parsing, sync
- **small**: in users' hands within weeks
- **easy to undo**

Good: validation rules, a price calculation, analytics events. Bad: login (all users, high risk) or the whole network layer (months without a result).

## Replace it in five steps

1. **Put an interface in front of the old code.** Release that. Nothing changes for users.
2. **Write the shared version** behind the same interface, with tests that describe what the old code *really* does, including its odd parts.
3. **Shadow.** Users get the old answer. The new code also runs, and you log where they differ.
4. **Switch slowly:** 1%, 10%, 50%, 100%, with a flag that switches back without a release.
5. **Delete the old code.** A migration is not finished until the old code is gone. Half-finished ones are the expensive kind.

:::file 3-senior-pulsesync/core/rollout/src/solutions/kotlin/dev/pulse/rollout/M3Migration.kt | public suspend fun load(mode: Mode) | }

## What shadowing teaches you

The first report is usually a surprise: the *old* code has been wrong for years. In PulseSync, the legacy list gives an incident the wrong severity, and the shadow run finds it.

Now you must decide with the product owner: keep the behaviour or fix it? Never change it silently inside a migration. Then you cannot tell a migration bug from an intended change.

:::warn Shadow only what is safe to run twice
Reading and calculating are safe. Sending a payment or an email is not. For those, compare what *would* be sent.
:::

## Bring the iOS team along

A migration fails for human reasons more often than for technical ones. Ask an iOS developer to review the API before you build it. Fix their complaint about it first. If a crash comes from shared code, look at it on the same day.

:::drill Build the runner that compares old and new code on real traffic without any risk to users.
hint: Run `legacy()` first and keep its result. If it throws, let it out, exactly as before.
hint: Only then, if sampled, run `shared()` in a `try`. Rethrow `CancellationException`.
hint: Report a mismatch when the results differ, or when `shared()` threw anything else.
why: This drill runs the new code before returning, which is simple but makes the user wait. In PulseSync's milestone 3 it runs in a separate scope.
:::

:::quiz Shadow mode shows that the old code rounds prices wrongly. What do you do?
- Fix it in the new code, as that is an improvement | Prices change on switch day, and nobody agreed to that.
* Copy the behaviour, then raise it as a decision | Right. First migrate without a change. Then change on purpose, visibly.
- Ignore it, since the difference is only one cent | A cent times a million orders is a letter from the auditor.
:::

:::quiz Which first piece gives a KMP migration the best start?
* The validation rules that differ between apps | Right. Small, no UI, and both teams already feel the pain.
- The login flow, since every user goes through it | A mistake locks everybody out. It is a poor place to learn.
- All of the network code, to finish the hard part | Months pass before anyone sees a benefit.
:::
