# How to write a lesson

Model: `lessons/0001-your-first-vulnerability.html`. Read it completely first, then `assets/lesson-engine.js` (the comment at the top), `practice/ex01/`, `MISSION.md` and `NOTES.md`.

## The learner
Junior Android developer: knows Kotlin, Android Studio, Gradle, basic REST. New to security, and little backend experience. Explain every security term the first time in one plain sentence. Goal: mid-level application security engineer with an Android specialty in 2027.

## Files for lesson NNNN
| File | Content |
|---|---|
| `lessons/<file from assets/curriculum-data.js>` | The lesson |
| `assets/cards/NNNN.js` | 4 to 6 recall cards, same format as `0001.js` |
| `practice/exNN/` | The exercise on the learner's own computer, with a `README.md` |
| `reference/<sheet>.html` | One printable cheat sheet for a group of lessons |

**Do not edit** `assets/curriculum-data.js`, `assets/lesson-engine.js`, `assets/styles.css`, `practice/*.kts` in the root, `master-plan.html`, or another lesson. If you need a change there, say so in your report.

## Page skeleton
```html
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Lesson N: Title</title>
  <link rel="stylesheet" href="../assets/styles.css">
</head>
<body data-lesson="NNNN">
<main>
  <section>
    <p class="lead">What the learner can do after this lesson.</p>   <!-- the engine adds tags, title, contents, links -->
  </section>
  <section id="warmup"><h2>Warm-up</h2><p>Answer aloud before you open each card.</p><div data-recall="0001 0005"></div></section>
  <!-- teaching sections: <section id="..."><h2>1. ...</h2> -->
  <section id="quiz"><h2>N. Quiz</h2><p>...</p><div id="quiz-mount"></div></section>
  <section id="real"><h2>N. Do it for real</h2>...</section>
  <section id="recall"><h2>N. Remember it</h2>...<div data-own-cards></div></section>
</main>
<script src="../assets/curriculum-data.js"></script>
<script src="../assets/cards/0001.js"></script>   <!-- every lesson named in data-recall, plus its own -->
<script src="../assets/cards/NNNN.js"></script>
<script src="../assets/lesson-engine.js"></script>
<script> Course.lab(...); Course.quiz(...); </script>
</body></html>
```
`data-toc="short name"` on a section shortens its name in the contents. A lab needs `<div class="lab" id="lab-x"><div class="lab-head"><h3>Lab 1: ...</h3></div><p>task</p></div>`; the engine adds the editor and buttons. The warm-up names 1 to 3 earlier lessons, one of them well back. Cards of a lesson that is not written yet do not exist: use only lessons with a lower number, and expect 0001 to exist now and the others soon.

## Order inside a lesson
1. **Touch the problem** within the first two minutes: a small live demo, a log, a request, a piece of code. 2. Name it in few words. 3. **Break** it (lab). 4. Show the cause in real Kotlin, or in the real config. 5. **Fix** it (lab). 6. **Prove** it (test, rule or review). 7. Report or decide. 8. Quiz. 9. Do it for real. 10. Recall.
Two or three tasks per lesson, at least one of them a code or text lab. Design lessons may use `Course.decide` for the others. About 45 to 75 minutes of reading and labs. Teach one thing deeply instead of listing everything. Cut what the learner does not need for the task.

## Labs
- JavaScript, small, realistic, readable by a Kotlin developer. `text: true` for XML, YAML, SQL, Dockerfile, rules.
- A lab must work: the starter fails some checks without crashing, the final answer passes all, wrong or half answers fail. Test at least two wrong answers yourself, including the most tempting half fix.
- Checks on a fix always test both: the attack fails, and honest users can still work. Name attack checks `ATTACK: ...`.
- A failure message tells what happened and what it means, without giving the answer.
- Checks judge behaviour, not wording. For text labs parse simply and accept other correct ways to write it.
- Attack labs state a scope. Only invented systems, reserved names (`example.com`, `.test`, `127.0.0.1`), harmless payloads. Never a working attack on a real product, and no techniques for hiding from defenders.
- Two to four hints that go from idea to almost-code. A final answer with the style you would want in a real review.

## Quiz
6 to 8 questions, at least two with code. Four options, **the same number of words in each**, similar length, one correct. The correct option must not always be the longest. Wrong options are mistakes people really make. Every option gets a `why`. Options are shuffled: never write "option A" or "the first answer".

## SplitSafe, the product in every lesson
An app for sharing bills: Android client (`com.splitsafe.app`), Spring Boot API in Kotlin (`com.splitsafe.api`), and an AI assistant called Penny that reads receipts and answers questions.
- People: Ana, Ben, Cleo, Dora (users), Sam (support, `role: "support"`), Pat (partner). Attackers get no comic names: say "an attacker" or use Ben against Ana.
- Things: `groups` (a household or trip; the tenant), `receipts` (`id, ownerId, groupId, shop, cents`), `balances`, `payments` ("settle up"), `invites`, `attachments` (photo of a receipt).
- Paths: `/receipts/{id}`, `/groups/{id}/receipts`, `/payments`, `/invites`, `/login`, `/me`. Tokens in demos: `token-ana`, `token-ben`.
- Money in cents. Example receipts: Corner Bakery, City Trains, Dr. Weber dentist, City Pharmacy.

## Words
Plain English for someone who may not be a native speaker. Short sentences, no hype, no filler, no em dashes. British spelling, as in Lesson 1. Use the words from Lesson 1: BOLA (mention IDOR as the older name), trust boundary, scope, finding, authentication, authorization, deny by default. Never promise that the course makes someone senior or gets them a job.

## Facts
Never rely on memory for versions, standards, law, defaults or tool flags. Check the official page, and link it next to the claim. Link two to six good sources per lesson, and name one as the best source. The project's agreed editions are in the `#standards` table of `master-plan.html`. If you cannot confirm something, leave it out.

## Exercise on the learner's computer
- Prefer Kotlin/JVM without Docker. Layout and Gradle as in `practice/ex01`: `exNN/starter`, `exNN/solution`, `exNN/judge` (tests shared by both), package `exNN`. The root build finds the folder by itself. Extra libraries go into `exNN/extra.gradle.kts`.
- The starter must compile, and fail exactly on the planted bugs. The solution must pass everything. Servers bind to `127.0.0.1:8099`.
- When a tool is the point (Burp, Semgrep, jadx, Docker...), give exact commands that you ran yourself. On this machine Docker, Kubernetes and Terraform are **not** installed. If you could not run a command, say so in the README ("not tested on this computer") and in your report. Do not install anything system-wide: use a virtual environment (`python3.11 -m venv`) or a downloaded binary in your scratch folder.
- End with something for the portfolio in `practice/findings/`: a finding, test, rule or diagram.

## Before you hand over
```sh
node tools/check.mjs NNNN --links --shots <scratch folder>     # then look at the picture
cd practice && ./gradlew --console=plain :exNN:starter:test :exNN:solution:test --continue
```
Fix every BAD line. Other people build their own lessons in this folder at the same time: check only your own numbers, touch only your own files, stop only processes you started, never run `./gradlew --stop`, do not commit. Delete your `build/` folders at the end.
Run independent checks at the same time, and keep any script you write under about a minute.

**Report back in under 250 words:** files written, what you tested and the result, what you could not test, facts you could not confirm, and anything another lesson must know.
