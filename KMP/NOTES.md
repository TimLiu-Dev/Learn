# Working notes

## What the learner wants

- Goal: junior Android developer to mid-level, then senior KMP engineer in 2027. See `MISSION.md`.
- Real, production-quality code in every lesson.
- Practice with checks and quick feedback, hints in steps, and an explained solution.
- Quizzes with options of similar length. Explain why the right one is right and why each other one is wrong.
- Clean pages with shared assets, short reference sheets, and projects that can go in a portfolio.
- Three projects, one for each level.

## How the course is built

- Sources are in `tools/lessons` and `tools/reference`. Never edit files in `lessons/` or `reference/` by hand, because `python3 tools/build.py` writes them again.
- The builder stops on broken local links, quizzes whose length gives the answer away, and code excerpts that no longer exist.
- Practice in the browser compares text and says so. Practice that must compile runs through Gradle in `projects/`.
- Code excerpts come from the projects with `:::file`. Change the project, run its tests, then build the pages.
- Glossary words are fixed. Use them the same way everywhere.

## Teaching

- Start each session by asking for *Copy my progress* and one thing that was hard.
- Give hints before answers. For a drill, ask what the failing test says.
- Write a learning record only when there is proof of understanding, not when a lesson was read.
- Seniority: be honest. The course cannot replace work with real users.

## Look at again

- **When SKIE supports Kotlin 2.5:** raise Kotlin in all four version catalogs, together with KSP. Then run every test.
- **When Swift export becomes stable:** rewrite lesson 29 and the Swift sheet.
- **Every three months:** check the versions in `tools/reference/gradle.md` and run `python3 tools/check_links.py` for the external links.
- Until Xcode's licence was accepted, the iPhone apps could not be linked or started here. Common and iOS Kotlin code was compiled, and PulseSync's Swift was type-checked against the real framework header. The other two were checked for syntax and names. Check them first when Xcode works.
