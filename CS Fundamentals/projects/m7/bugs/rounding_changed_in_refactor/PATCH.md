# rounding_changed_in_refactor

Applies to: `solution_java/src/main/java/libsys/domain/Plan.java` (copy this folder's `src/` over a copy of `solution_java`).

**The mistake.** A tidy-up 'fixed' the first-month fee to match the comment ("rounded to the nearest cent"): it now rounds where the legacy truncated. 499 * 29 / 31 = 466.8 becomes 467 instead of 466. A refactor that changes rounding is a behaviour change.

**The change:**

```diff
- return Money.ofCents(monthlyFee.cents() * daysCharged / length);
+ return Money.ofCents(Math.round((double) monthlyFee.cents() * daysCharged / length));
```

**The checker:** stage 1 FAIL · small_01.csv: first difference at output line 4, expected `OK join M001 Lovelace, Ada STANDARD first month 4.66`, got `... first month 4.67`, with the hint that the comment says "rounded" but the code truncates.

**The unit test that catches it first:** PlanTest.firstMonthIsProRataAndTruncated (the 2025-01-03 row).
