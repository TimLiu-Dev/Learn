# unstable_tiebreak (applied to solution_java)

Change in `Analyzer.java`: the top-10 heap orders by latency only.

```diff
     private static final Comparator<SlowRequest> DROPS_OUT_FIRST =
-            Comparator.comparingInt(SlowRequest::latencyMs)
-                    .thenComparing(Comparator.comparingInt(SlowRequest::lineNo).reversed());
+            Comparator.comparingInt(SlowRequest::latencyMs);
```

The patient sorted every request with a stable sort, so among equal latencies the earliest
lines won, in file order. Without the tie-break the heap drops and returns equal requests in
whatever order its array happens to hold. On the generated logs ties at the top are rare, so
the small log still passes; ties.log has eleven requests at 500 ms and one at 900 ms.

Checker output:

```
FAIL stage 2 · same report on edge case ties.log
       First difference at line 42 (section SLOWEST REQUESTS):
         same:     "     900       15    200  GET /slow"
         expected: "     500        1    200  GET /zeta"
         got:      "     500       10    200  GET /theta"
       Rule for this section: top 10 by latency; equal latencies keep file order (lower line number first), ...
```

A unit test that catches it: feed 12 equal-latency requests and one slower one, expect lines 1..9.
