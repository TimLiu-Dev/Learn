title: Release with flags and signals
win: release a risky change so that you notice problems first and can turn it off.
minutes: 40
read: Service level objectives | https://sre.google/sre-book/service-level-objectives/
also: [Feature toggles](https://martinfowler.com/articles/feature-toggles.html)
also: [Android vitals](https://developer.android.com/topic/performance/vitals)
also: [Blameless postmortems](https://sre.google/sre-book/postmortem-culture/)
---
A web team can undo a release in a minute. You cannot. Installed apps stay installed, and some users never update. So build the way back **into** the app.

## Flags

A flag separates "the code is on the phone" from "the code is running". Three rules keep flags healthy:

1. **The default is the old, safe behaviour.** The first start has no connection and gets no config.
2. **Decide once per session.** If a flag changes while someone fills in a form, the screen changes under their fingers.
3. **Every flag has an owner and an end date.** Old flags are untested combinations. Ten flags make 1,024 versions of your app.

## Buckets that stay put

A rollout to 10% must pick the **same** 10% each time, on both phones. Put flag and user into a hash and take the remainder by 100. Below the limit means on. Raising the limit from 10 to 20 then only adds people.

## Know before the users write to you

Choose a few numbers that describe what users feel, and a limit for each:

| Signal | Example limit |
|---|---|
| sessions without a crash | at least 99.8% |
| sync finished within 24 hours | at least 99.5% |
| cold start, slowest 5% of phones | under 2 s |
| "server refused my change" | under 0.1% |

Split them by version, platform and flag. A total of 99.8% can hide a new version at 96%.

Agree **before** the release what will make you stop: "If crash-free sessions of the new group fall more than 0.2 points below the old group, we switch it off." At three in the morning nobody wants to discuss it.

Small groups give noisy numbers. With 200 users, one crash is 0.5%. Wait for enough sessions before you believe a difference in either direction.

## When it goes wrong

First stop the damage: flag off, rollout halted. Tell people what is happening. Only then look for the cause. Afterwards, write down what happened, without blame. The question is not "who?" but "**why was this possible, and what will catch it next time?**"

:::drill Write the function that decides who is in a rollout. It must agree on every phone.
hint: Start with `2166136261u` as a `UInt`. Unsigned arithmetic wraps around by itself.
hint: For each byte: `hash = (hash xor byte.toUByte().toUInt()) * 16777619u`.
hint: The bucket is `(hash % 100u).toInt()`, and the answer is `bucket < percent`.
why: The flag name is part of the input, so that the same unlucky users are not first for every experiment. `toUByte()` matters because Kotlin bytes are signed, and non-English letters would otherwise give wrong values.
:::

:::quiz A new sync engine is at 5%. Its group has 0.4 points more crashes. What do you do?
* Switch it off now, and look for the cause after | Right. It costs users nothing. That is why you built the flag.
- Raise it to 20%, to get numbers you can rely on | You would add people to something that looks harmful.
- Wait for the next release, with a fix included | Users crash for days, although one switch would stop it.
:::

:::quiz Why should the flag's name be part of the hash?
- It makes the calculation harder to guess by users | It is not a secret, and does not need to be.
* Else the same people get every new risk first | Right. With only the user id, the same 5% would test everything.
- It is required, so that the hash is long enough | The length of the input does not matter here.
:::
