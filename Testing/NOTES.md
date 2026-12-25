# Teaching Notes & User Preferences

- **Learner:** junior Android developer (Kotlin, Android Studio, Gradle, Compose, ViewModels). No lesson was started as of 2026-12-23.
- **Study order** (the order in `assets/curriculum-data.js`, shown as step numbers in `master-plan.html`; file numbers are not the order):
  0001–0013, 0027–0031, 0032, 0014, 0033, 0015–0018, 0023, 0024, 0022, 0034, 0019–0021, 0025, 0026.
- **Lesson format the learner asked for:**
  - Interactive HTML lessons, `./lessons/NNNN-<name>.html`.
  - Java and Kotlin examples side by side in Part 1A.
  - Browser labs with automatic checks, mutants, hints and a final answer.
  - Quizzes whose options have the same number of words, with an explanation for every option, right or wrong.
- **How the engine behaves:** quiz options are shuffled, so never refer to an option by letter. A wrong answer needs a retry. The pasted reference answer does not count as passing a lab. Lab drafts are saved. Labs are synchronous JavaScript.
- **Real practice matters most.** `practice/` has the short exercises (PIT judges the learner's tests). `projects/pulsecart-android` and `projects/pulseorder-spring-boot` are working apps where the learner writes the tests and `bug-hunt.sh` judges them. `projects/shop-tests-kotlin` tests both from outside (REST Assured, SQL, Selenium, Appium). When an exercise changes, run both sides: the solution must catch every bug, and the starter must not.
- **When adding a lesson:** add it to `curriculum-data.js`, fix previous/next links on both neighbours, and add two cards to `assets/review-cards.js`.
- **Ports:** PulseOrder uses 8080 and its database 56418. The bug hunt of `shop-tests-kotlin` uses 8090 and 56419. Other courses on this computer use 54329 and 55432.
- **Tone:** plain words. Do not promise that a course makes someone senior. CV lines use only numbers the learner measured.
- **Facts that will change:** Firebase Test Lab ends 2027-09-30 and its replacement was in preview in December 2026. Check it, and tool versions, when Lesson 0024 comes up.
