M7 · LEGACY RESCUE  (mini project, after L58)
=============================================

You inherit LIBSYS, Riverside Libraries' membership and billing batch: ~1,100 lines of
Java you didn't write. Pin its behaviour with a golden master, break its dependencies,
refactor it into a hexagonal design in small PRs, fix two known bugs on purpose, and
write the ADRs. The full brief, spec and hints are on the page: projects/m7-legacy-rescue.html

SETUP
  mkdir -p ~/katas && cp -R starter_java ~/katas/m7   # or starter_kotlin (same Java legacy, Kotlin-ready build)
  cd ~/katas/m7 && git init -b main && git add . && git commit -m "LIBSYS 2.3 as received"
  git switch -c pin-it-down
  ./gradlew installDist                # builds build/install/libbatch/bin/libbatch
  ./gradlew test                       # 1 test FAILS on purpose: the golden master (milestone 1)

RUN THE PROGRAM
  build/install/libbatch/bin/libbatch --today 2025-03-31 src/test/resources/golden/inputs/small_01.csv
  Every input file starts with "# --today YYYY-MM-DD": the date to pass.

RUN THE CHECKER (from your project folder; COURSE = the course folder)
  java "$COURSE/projects/m7/check/Check.java" build/install/libbatch/bin/libbatch --stage 1
  --stage N runs stages 1..N.  --fuzz K uses K generated inputs instead of 200.
  The checker compiles and runs the reference legacy itself (check/reference/), so it needs a JDK.
  Failures save the input, expected and actual output under build/m7-check/.

STAGES
  1  CLI behaviour and the two small inputs, byte for byte   (the starter FAILS: finish the --today seam)
  2  all 7 provided inputs in golden/inputs
  3  200 seeded generated inputs
  4  the two bug fixes (PAY in exact cents; due date = on time), everything else unchanged
  5  a 50,000-event input in under 20 s
  Stages 1-3 accept the legacy with or without the two fixes, so you can characterise first.

FILES
  golden/inputs/*.csv     provided inputs (also copied into each starter's src/test/resources)
  golden/legacy/*.out     their outputs from the legacy (after the seam is finished)
  tools/GenEvents.java    seeded input generator:  java tools/GenEvents.java <seed> [members events]
  tools/record_golden.sh  re-records golden/legacy from check/reference
  tools/verify_bugs.sh    applies each bugs/* variant to solution_java and runs the checker
  bugs/                   five seeded mistakes, each with PATCH.md
  solution_java/, solution_kotlin/, solution_notes.md   open only after your checker is green

Turn AI completion off. Commit after every green step; one kind of change per commit.
