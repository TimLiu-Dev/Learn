title: Get the job
win: present your projects truthfully and prepare for the four kinds of interview.
minutes: 45
read: KMP case studies, to know why companies choose it | https://kotlinlang.org/case-studies/?type=multiplatform
also: [Portfolio](../../Android/lessons/0073-resume-crafting-portfolio-showcase.html) and [live coding](../../Android/lessons/0074-live-coding-interview-tactics.html) in your Android course
also: [Design and interview sheet](R:design)
also: [Kotlin Slack](https://surveys.jetbrains.com/s3/kotlin-slack-sign-up), with channels for multiplatform and for jobs
---
Be honest with yourself first. This course and three projects can make you a convincing **mid-level** candidate. **Senior** is something you show by having done it: a system that ran for a while, a decision that you regretted, people you helped. Use the lessons to find and do that work in your current job. Do not try to replace it.

## Do senior work where you are now

You do not need the title. Within a few months you can:

- move one small rule of your current app into a shared module, with a flag
- write the ADR for something everybody argues about
- take the crash that nobody wants, and write down what you learned
- review every day, and help a newer colleague ship something

Each one becomes a story that no course can give you.

## Your portfolio

Two finished projects are better than six started ones. The first screen of the README should answer: what is it, what does it look like on both phones, what was hard, what did you decide, and how do I run it?

**Write only what is true and what you can explain.** "Cut start time by 40%" invites "how did you measure that?" If you have measured numbers, use them. If not, describe the problem and the solution.

Say which parts came from this course. The projects start from a template with tests. Your milestone 5, your releases and your changes are your own, so put those first.

## Four kinds of interview

| Kind | What they want to see | Prepare with |
|---|---|---|
| Coding | clear steps, tests, talking while you think | the 17 drills, without hints |
| KMP knowledge | reasons, not definitions | the review page |
| System design | questions, sums, trade-offs | [lesson 44](L44) |
| Behaviour | something you did, and learned | five written stories |

For the last one, use four parts: the situation, your task, what **you** did, and what came of it. Include one real failure. "I work too hard" is not a failure.

## Questions you should expect

:::recall When would you advise a company **not** to use KMP?
When the apps share little logic. When the iOS team is against it and nobody has time to win them over. When the product is mostly platform features, such as widgets or camera effects. When there is only one platform. If you can answer this well, people believe your reasons in favour too.
:::

:::recall How does Kotlin code run on an iPhone?
The compiler turns it into native machine code inside a framework. There is no virtual machine. The framework contains a small runtime with a garbage collector. Swift sees it through Objective-C headers or, with Swift export, directly.
:::

:::recall KMP or Flutter?
Flutter shares everything, including the UI, in Dart. KMP lets you choose how much you share, and Android developers keep their language and libraries. Flutter suits a new app with one team. KMP suits existing native apps, or teams that want native UI. Name one advantage of each and ask what they already have.
:::

:::quiz An interviewer asks something you do not know. What is best?
* Say so, then reason aloud from what you do know | Right. They see how you deal with the unknown, and you do that every week at work.
- Give a confident answer and move on very quickly | The next question goes deeper, and your other answers lose their value.
- Say you do not know, and wait for the next topic | Honest, but they learn nothing about how you think.
:::

:::quiz Which story shows senior behaviour best?
- "I rewrote the module alone over one weekend" | It shows energy. A team may hear "nobody else knew about it".
* "I saw the risk, agreed a limit, and we stopped" | Right. You used judgement before the damage, with other people, and it had an effect.
- "I always finish my tickets before the deadline" | That is expected from anyone, and it says nothing about judgement.
:::

:::steps Do it now
- Write your five stories, half a page each.
- Do one mock interview of each kind. Use your teacher for three, and a real person for one.
- Read ten KMP job ads. List what appears in at least five of them, and compare it with this course.
:::
