title: Project: lead PulseSync
win: take a system from a design to a safe release, with your reasons in writing.
minutes: 1800
read: Site Reliability Engineering: launch checklist | https://sre.google/sre-book/reliable-product-launches/
also: [PulseSync: milestones and commands](P:3-senior-pulsesync/README.md)
also: [Design and interview sheet](R:design)
---
PulseSync shows incidents to people on call. The code is not much larger than FieldNotes. What is new is that you make the decisions, and that there is an old app to replace.

It uses the other design from [lesson 5](L5): shared logic, with Jetpack Compose on Android and SwiftUI on iOS.

## Part 1: build

| Milestone | Lessons | Done when |
|---|---|---|
| 1. A feed you can trust | 19, 43 | `:core:realtime` tests pass |
| 2. Optimistic actions | 22, 36 | `:feature:incidents` tests pass |
| 3. Safe migration | 39, 43 | `:core:rollout` tests pass |
| 4. The SDK for Swift | 38 | `:pulse-sdk` tests and `checkKotlinAbi` pass |

## Part 2: lead

Nobody can test these for you automatically. They are the reason that this project is called senior.

:::steps Lead it
- **Design.** Write two pages before milestone 1: goals, limits with numbers, a drawing, two options you rejected.
- **Decide.** At least three ADRs, each with what it costs.
- **Measure.** Cold start and memory of a release build on a slow phone, before and after one improvement. Write down how you measured.
- **Release.** Write the rollout plan: stages, signals, limits for stopping, who decides.
- **Break it.** Ask someone to put a bug into your code. Find it from signals and logs only.
- **Look back.** Write a postmortem of that incident: timeline, cause, what will catch it next time.
- **Defend it.** 45 minutes with your teacher as a sceptical principal engineer.
:::

:::quiz Your design is finished. A colleague finds a serious hole in it. What is a good reaction?
- Defend it, as you have thought about it for longer | Then people stop telling you about holes.
- Start again from the beginning, to be on the safe side | One hole rarely means that everything is wrong.
* Thank them, change it, and note why in the ADR | Right. It was found on paper, where it costs an hour, not in production.
:::

:::quiz All milestones pass. When is PulseSync finished as a senior project?
* When others can run, judge and change it | Right. The reasons are written down, the risks are known, and it does not depend on you.
- When the test coverage has reached 100 percent | Coverage says that lines ran. It says nothing about decisions.
- When it uses every technique from this course | A senior leaves out what the problem does not need.
:::

## Can you explain it?

:::recall Why does the feed treat silence as a lost connection?
After a network change, a phone can hold a socket that reports no error and receives nothing. The server promises a heartbeat every ten seconds, so 25 seconds without any message means that something is wrong.
:::

:::recall Why does the acknowledged state stay after the server has said yes?
The reply and the feed are two separate paths. The reply can arrive first. If the row showed the feed's state at once, it would jump back to OPEN and then to ACKNOWLEDGED. So the local state stays until the feed agrees.
:::

:::recall What would you do differently now?
Only you can answer. If nothing comes to mind, you have not looked closely enough yet. Interviewers love this question, because the answer cannot be learned by heart.
:::
