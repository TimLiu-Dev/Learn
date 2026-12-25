# Notes for the teacher

## Learner
- Junior Android developer (Kotlin, coroutines, Retrofit, Gradle, Compose). New to Python, servers and AI, as far as we know.
- Goal order: mid-level AI engineer in 2027, then senior. Never say that the course makes someone senior.
- Mac M5 Max with 128 GB, Galaxy S25 Ultra. oMLX with local models is installed. Docker is not.
- Wants plain words, runnable code with hints and answers, quizzes with options of equal length and a reason for each option.
- Assumed, not confirmed: 8 to 10 hours a week. Ask.

## Course
- 47 lessons in three stages. `assets/course-map.js` is the only place for order, titles and times. The h1 of a lesson must be the same as its title there.
- `lessons/0007-tool-calling.html` is the pattern for new lessons.
- `practice/` and `projects/*` are for the learner. `practice-solution/` and `projects/*-solution/` are the sources. `tools/make-starter.py` makes the first from the second.
- **`make-starter.py --force` deletes the learner's work.** After they have started, never use it. Copy single changes by hand.
- Do not open or quote a solution folder while the learner works on a milestone. Give hints, not code.
- Progress is stored in the learner's browser. You cannot see it. Ask.
- A learning record needs evidence, for example passed tests or a good explanation. Reading is not evidence.

## Checks after a change
```bash
python3.11 tools/check-course.py            # labs, quizzes, links between pages
node tools/check-in-browser.mjs             # all labs and quizzes in a real Chrome
cd projects/micro-coder-solution && pytest  # and the other solution folders
cd practice-solution/training && pytest     # in its own environment, see its README
```

## Tested on 2026-12-24
- All labs in Chrome. All project tests on Python 3.11.
- With a real local model (Inkling-2-Mini in oMLX): the practice programs, the Docs Assistant (server, 32 questions), Micro-Coder on its ten tasks, and an AegisCoder run that was stopped with `kill -9` and continued.
- The training exercise (0021, 0022) on this Mac: 60 test messages, three training runs with 44, 46 and 45 right. The larger model without training had 60.
- Three agents tried the projects from the starter folders alone, without the solutions. Every unclear text and every gap in the tests that they reported and that mattered was repaired. They are not beginners: expect the learner to find more. Ask what was unclear, and repair the text.
- The Docs Assistant got 32 of 32 questions. This set is easy: the learner must add harder ones.
- Micro-Coder solved 10 of 10 tasks in one run and 7 of 10 in the next, with the same model. The failures of the second run were `event-bus`, `slugify` and `versions`, which other runs solved. One repeated failure was read: a real mistake of the model, found by a hidden test. Use this when the learner reports a number from one run (lesson 0040).
- AegisCoder: stopped with `kill -9` after a compaction and continued. The saved summary was used again.

## Not tested
- `docker build` and `compose.yaml` of Project 1: there is no Docker on this Mac. The GitHub workflow passes `actionlint`, but it never ran.
- The deployment of lesson 0019. The commands come from Google's documentation of December 2026. Nobody ran them.
- A hosted model. The code uses the official SDK, but it ran only against the local server.
- The `adb` commands of lesson 0045, and Linux or Windows.
- `sandbox-exec` works on this macOS, but Apple calls it deprecated.

## Will be out of date first
Prices, model names, cache rules (0003, 0015), image limits (0024), the MCP version (0038), the platform commands and free plans (0019), the training library (0022), benchmarks (0040), job numbers (0001), and the names of OpenTelemetry fields (0017). Check them when the learner arrives there.
