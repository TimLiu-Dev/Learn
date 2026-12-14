# Performance Clinic: write-up (example)

**Patient:** `logreport` (Kotlin starter). **Machine:** Apple M5 Max, 128 GB RAM, macOS, JDK 26.0.1, default GC.
**Input:** the checker's log, `java tools/LogGen.java` (seed 2027, 1,000,000 lines, 82 MB).
**Timing:** whole-process wall time, one warm-up run, then the median of 3. Your numbers will differ; the order of the fixes should not.

## Result

| | Patient | Fixed |
|---|---|---|
| Time, default heap | 34.5 s | 0.39 s (**88x**) |
| With `-Xmx64m` | `OutOfMemoryError` after 2.9 s | finishes, 0.39 s |
| Live heap mid-run | 696 MB (`jcmd GC.class_histogram`) | does not grow with the file, apart from one `int` per request |
| Output | reference | byte-for-byte identical (golden tests + checker stages 1–2) |

Checker: `PASS stage 3 · 102.8x faster than the patient (patient 39.05 s, yours 0.38 s; …)` (the patient's time varies by about 15% from day to day), `PASS stage 4`.

## Diagnosis: the profile, not my guesses

Before touching the code I froze the patient (`cp -R build/install/logreport ../m3-baseline`) and recorded golden outputs for `data/small.log` and every `data/edge/*.log`.

My guesses from reading the code were the regex compiled per line, `line += ch`, and `String.format`. The first recording (`LOGREPORT_OPTS="-XX:StartFlightRecording=filename=s0.jfr,settings=profile"`, then `jfr view hot-methods s0.jfr`) disagreed:

```
java.util.LinkedList.node(int)                1,771  72.02%
clinic.Analyzer.distinctUsers(List)             341  13.87%
java.util.ArrayList.grow(int)                    51   2.07%
sun.nio.cs.UTF_8$Decoder.decodeLoop(...)         40   1.63%
```

`jfr print --stack-depth 6 --events jdk.ExecutionSample` showed that `LinkedList.node` was being called from `sessionsByUser`. That function calls `userTimes[i]` on a `LinkedList`, and each call walks the list from one end. Ten users in the log have about 25,000 requests each, so that loop is quadratic exactly where the data is biggest.

Memory: `jcmd <pid> GC.class_histogram` 15 s into a run showed 696 MB live for an 82 MB file. The top classes were 7.0 M `byte[]` (301 MB) and 7.0 M `String` (168 MB): seven strings per line: the line itself (held by both the line list and the `ParseCache`), five parsed fields and the endpoint key. Then 1.0 M `LogLine`, 1.9 M `LinkedList$Node`, 1.0 M `HashMap$Node` (the `ParseCache`, static and never cleared), 1.0 M `Instant` and 0.9 M boxed `Long`. JFR's `memory-leaks-by-class` view pointed at the same classes.

## Treatment, one change at a time

After every change I rebuilt, re-ran the golden tests, re-timed, and profiled again.

| # | Change | Time | What the profiler showed next |
|---|---|---|---|
| 0 | patient | 34.5 s | `LinkedList.node` 72% |
| 1 | per-user times in an `ArrayList`, not a `LinkedList` | 11.2 s | `distinctUsers` 47% (`List.contains` over 3,000 names, called three times) |
| 2 | distinct users in a `LinkedHashSet` | 5.7 s | spread out: UTF-8 decoding, `HashMap`, Kotlin collection helpers; now 6x, a stage-3 pass |
| 3 | `bufferedReader().useLines` instead of `read()` per char plus `line += ch` | 4.5 s (noisy, 3.8–5.5) | regex matching, hashing |
| 4 | both regexes compiled once; string template instead of `String.format` | 2.8 s | `HashMap.putVal` (the cache), GC: 13 pauses, 259 ms in total |
| 5 | `ParseCache` removed, `ArrayList` for requests | 2.4 s | still `OutOfMemoryError` with `-Xmx64m`: every line and record is still held |
| 6 | streaming rewrite: one pass, running totals, `IntArray` latencies per endpoint (one sort per endpoint), a size-10 heap for the slowest requests, a hand-written parser, date-part cache instead of `Instant.parse`, no exceptions for `"-"` | **0.39 s** | nothing above 15%; the JVM's startup is now a visible share |

What I measured in step 6, by putting single pieces back into the final version (median of 5):

- **Hand-written parser vs the regex compiled once:** 0.96 s → 0.39 s.
- **Endpoint normalisation by hand vs per-line `Regex` plus `String.format`:** 0.66 s → 0.39 s.
- **Compiling the parse regex per line again:** 1.32 s. That is 3.4x slower than my best, yet still 26x faster than the patient, so the checker's stage 3 would not catch it. Only comparing against my own last number would.

## Keeping the output identical

- **Parser.** The parser is differential-tested against the patient's regex parser (`LineParserTest`). It covers the provided logs, 50,000 randomly damaged lines, and `2026-02-30`, hour 24/25 and second 60. Anything with an unusual time goes to `Instant.parse`, so its answer is the original's.
- **Slowest requests.** The patient's stable sort put equal latencies in file order. The heap needed an explicit tie-break on line number. `ties.log` and a unit test pin this down.
- **Sessions.** Sessions compare each request with the same user's previous request in file order, not in time order. Keeping just the last time per user is therefore exactly equivalent; `out_of_order.log` pins this down.
- **Percentiles.** Nearest-rank: `sorted[ceil(p·n/100) − 1]`, computed with integers. A unit test covers `n = 2, p = 50`, where the "obvious" `p·n/100` index is wrong.

## What I did not change, and why

- **`ReportWriter`'s `out += …`.** It looks bad, but the report is about 50 lines and the profiler never showed it. I rewrote it only because the `Stats` type changed.
- **Parallelism.** Everything above is single-threaded. Splitting the file across threads is a stretch goal after phase 8 (L26–L29); at 0.39 s, JVM startup and reading 82 MB are a large share anyway.

## Risks

- `LineParser` caches the last date it saw, so it is not thread-safe; it is documented as such.
- Memory still grows by 4 bytes per request for exact percentiles. A log 100x bigger would need a histogram or a sketch, and that would change the output (approximate percentiles), so it is a product decision, not an optimisation.
