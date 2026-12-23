title: Design a mobile system out loud
win: lead a 45-minute design conversation from a vague question to clear trade-offs.
minutes: 60
read: Guide to app architecture | https://developer.android.com/topic/architecture
also: [System design interviews](../../Android/lessons/0070-android-system-design-interviews-framework.html) in your Android course
also: [Mobile system design, a free guide](https://github.com/weeeBox/mobile-system-design)
also: [Design and interview sheet](R:design)
---
"Design an app that shows incidents in real time." There is no right answer. The listener wants to see how you deal with an unclear problem, and it is the same skill you need at work.

## Five steps

| Minutes | Step | What you say |
|---|---|---|
| 0–8 | **Ask** | Who uses it? How many? Must it work offline? What is out of scope? |
| 8–12 | **Set limits** | "Updates within 5 s. The list opens in 1 s. Offline is read-only." |
| 12–22 | **Draw** | boxes for UI, state, sync, storage, server, and one arrow per flow of data |
| 22–38 | **Go deep** | pick the hardest part, not the one you know best |
| 38–45 | **Doubt** | what breaks first, what you would measure, what you left out |

People fail most often by drawing too early. If you skip the questions, you may solve the wrong problem very well.

## Do the sums

Numbers turn opinions into decisions.

> 20,000 people on call, one update every 10 seconds, 300 bytes each.

Polling every 5 seconds means 4,000 requests per second, and most answers are "nothing new". A WebSocket holds 20,000 open connections and sends 2,000 small messages per second in total if each person gets their own update. Both are possible. But a poll every 5 seconds keeps the phone's radio awake all day, and a socket works only while the app is open. So: a socket in the foreground, push in the background.

## Say what you give up

A senior answer has the form **"X, because Y, and it costs us Z"**:

> "I would keep incidents in memory and not in a database. They are out of date after minutes, and the list is short. It costs us an empty screen when someone opens the app offline. If on-call people work in basements, I would change that."

The last sentence matters most. It says which fact would change your mind.

## Typical deep questions

- Two people acknowledge the same incident within a second. What does each see?
- The phone was asleep for an hour. How does it catch up?
- What is shared between the phones and what is not, and why?
- A bad version is out. How do you find out, and what do you do?

PulseSync answers all four in code. Practise by explaining it.

:::recall Try it now: "Design photo upload for FieldNotes. People take 40 photos in a place with no signal." Take ten minutes, on paper, before you open this.
Look for these in your answer. **Questions:** size of the photos, may they be reduced, may it cost mobile data, how long can it take? **Sums:** 40 photos of 4 MB are 160 MB; reduced to 500 KB they are 20 MB. **Design:** save the file first, then a row in the database; upload in the background in pieces, so it can continue; an id made on the phone prevents doubles. **iOS:** a background `URLSession` continues when the app is suspended, but only from a file. **Doubts:** the phone is full, the login expires halfway, the note is deleted while its photo is uploading.
:::

:::quiz What do you do first when you are asked to design a chat app?
- Draw the layers, from UI through to the database | You do not know yet what the app must do.
- Name the libraries that you would like to use | It shows what you know, not how you think.
* Ask about users, scale, offline and the limits | Right. Two minutes of questions can change the whole drawing.
:::

:::quiz Which sentence sounds most senior?
* "Polling is enough, unless updates must be fast" | Right. It takes a position and names the fact that would change it.
- "WebSockets are the best choice for modern apps" | Best for what? There is no reason and no cost.
- "It depends on many things, so I cannot decide" | It does depend. Say on what, and then choose.
:::

:::steps Do it now
- Record yourself for 30 minutes: "Design PulseSync." Listen to it. How long did you ask before you drew?
- Do it again with your teacher as the interviewer, and ask for hard follow-up questions.
:::
