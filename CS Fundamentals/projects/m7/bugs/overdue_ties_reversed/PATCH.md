# overdue_ties_reversed

Applies to: `solution_java/src/main/java/libsys/application/Reports.java` (copy this folder's `src/` over a copy of `solution_java`).

**The mistake.** REPORT OVERDUE sorts ascending and then reverses the list. The biggest lateness still comes first, so it looks right, but loans with EQUAL lateness now come out in reverse borrow order.

**The change:**

```diff
- .sorted(Comparator.comparingLong(Row::late).reversed())
- .toList();
+ .sorted(Comparator.comparingLong(Row::late))
+ .toList()
+ .reversed();
```

**The checker:** stage 2 FAIL · edge_ties.csv: first difference at output line 19 (the first row of REPORT OVERDUE), expected `  M5 B9 Ninth due 2025-03-23 late 9 fine 2.25`, got `  M7 B21 Student Two due 2025-03-23 late 9 fine 0.90`, with the hint that ties keep borrow order (stable sort; ascending-then-reversed flips them).

**The unit test that catches it first:** BatchServiceTest.overdueReportKeepsBorrowOrderForEqualLateness.
