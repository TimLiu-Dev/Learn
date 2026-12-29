# Teaching notes

## The learner
- Junior Android developer, already studying Spring Boot (noted 2026-12-27). Goal: mid-level FDE in 2027, then senior through real work. See `MISSION.md`.
- Wants: a master plan as the map, code that runs inside the lesson, checks, hints, a final answer, quizzes that explain every option, and projects for the CV.
- Has not started the lessons yet (2026-12-27).
- Course now has 4 stages (60 lessons total): Stage 1 (32 mid-level FDE core lessons in Python/FastAPI/Postgres/AI/customers — the primary job-ready target), Stage 2 (18 senior FDE rigor lessons), Stage 3 (5 parallel/post-Stage-1 JVM/Spring Boot 4.1/Spring AI 2.0.2/Next.js bridge lessons), and Stage 4 (5 optional post-Stage-1 On-Device Android AI lessons, Path C-over-A). Also includes `reference/fde-cli-and-debugging.html` as a printable customer-site cheat sheet.

## Tone
- Plain words and short sentences. Compare with Kotlin or Android when it really helps.
- No hype, no promise that the course makes somebody senior, no invented numbers. Say where a number comes from.
- CV lines contain only what the learner measured. AegisOps has invented customers. Say so.

## How the course is built
- Study order: only in `tools/build-nav.mjs`. File numbers are not the order (0040 is step 2). After adding or moving a lesson run `node tools/build-nav.mjs`. It writes the navigation of each lesson and the tables of the master plan.
- Check: `node tools/check-course.mjs [NNNN]`. It runs all labs (the starter must fail, the answer must pass), counts the words of quiz options, and checks local links.
- `assets/quiz-engine.js` shuffles the options, so `correctIndex` may be anything. Never refer to an option by its position. Text in backticks is shown as code.
- `assets/practice-map.js` holds the real task of each lesson. A lesson is complete when labs, quiz and this task are done. Then it returns for review after 3, 10 and 30 days.
- Progress lives in the browser (`localStorage`).

## Projects
- `aegisops-solution/` is the source. `aegisops/` and `practice/` are generated from the solutions by `tools/make-starter.py`, which removes the parts for the learner. With `--force` it **overwrites the learner's work**. Do not run it after they have started there.
- Do not show solutions first. Ask what they tried, then give the smallest hint.
- Project 3 (`projects/real-user-project.html`) needs a real person. Help to find one from lesson 0002 on.

## Not yet tested
- The Docker image, GitHub Actions, a real Kubernetes cluster, `terraform apply`, and calls to a real model. Expect small repairs there, and correct the files afterwards.
- Checked without running them: the workflow, Dockerfile and Kubernetes files pass actionlint, hadolint and kubeconform. The files of the image start and answer.
- Every project milestone was solved from the docstrings and lessons alone, by a model and not by a beginner. So the time estimates are guesses: write down how long you really need.
