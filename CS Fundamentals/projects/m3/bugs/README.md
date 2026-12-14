# Seeded bugs

Each folder is a classic mistake made while optimising, applied to a copy of a reference
solution. They prove the checker catches it. To try one:

    cp -R ../solution_kotlin /tmp/bug && cp -R percentile_off_by_one/src /tmp/bug/
    cd /tmp/bug && ./gradlew installDist
    java <m3>/check/Check.java build/install/logreport/bin/logreport --baseline <your baseline>

| Folder | Applied to | Fails |
|---|---|---|
| percentile_off_by_one | solution_kotlin | stage 1 (small log) and stage 2 |
| unstable_tiebreak | solution_java | stage 2 (ties.log) |
| leak_reintroduced | solution_kotlin | stage 4 (OutOfMemoryError with -Xmx64m) |
| linkedlist_sessions_regression | solution_java | stage 3 (only 2.7x faster) |

Not a bug folder, but measured (solution_kotlin, 1,000,000 lines, median of 5 on an
Apple M5 Max): compiling the parse regex for every line again takes the run from 0.39 s to
1.32 s, and putting the per-line `Regex(...)` plus `String.format` back into `endpointOf`
takes it to 0.66 s. Both are real regressions (3.4x and 1.7x slower than the fix), yet both
are still more than 25x faster than the patient, so stage 3 passes. The checker compares
you with the patient; to catch a regression of your own, compare with your own last
measurement, which is why the write-up records one.
