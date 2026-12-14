# percentile_off_by_one (applied to solution_kotlin)

Change in `Analyzer.kt`, `percentile`:

```diff
-    val rank = (p * sorted.size + 99) / 100
-    return sorted[maxOf(rank, 1) - 1]
+    return sorted[minOf(p * sorted.size / 100, sorted.size - 1)]
```

"p% of n as a zero-based index" agrees with nearest-rank most of the time and is one too high
whenever p * n is a multiple of 100 (for example n = 68 at p50).

Checker output:

```
FAIL stage 1 · same report as the patient on the small log (1,500 lines)
       First difference at line 27 (section ENDPOINTS):
         expected: "       68     89    120    508    508  GET /api/users/{id}/orders"
         got:      "       68     90    120    508    508  GET /api/users/{id}/orders"
       Rule for this section: ... Percentiles are nearest-rank: rank = ceil(p * n / 100), value = sorted[rank - 1]. ...
```

Stage 2 also fails on crlf_no_final_newline.log and out_of_order.log (n = 2, p50).
A unit test that catches it: `percentile` of [10, 20] at p50 must be 10.
