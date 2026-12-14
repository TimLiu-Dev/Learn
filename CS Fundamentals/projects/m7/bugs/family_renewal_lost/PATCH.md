# family_renewal_lost

Applies to: `solution_java/src/main/java/libsys/domain/Library.java` (copy this folder's `src/` over a copy of `solution_java`).

**The mistake.** While extracting the renewal rule, the FAMILY exception (one extra renewal, buried in the legacy's nested ifs) was lost: every plan now stops at 2.

**The change:**

```diff
- int max = m.plan().maxRenewals(); // FAMILY gets 3: the edge case extractions lose
+ int max = 2; // extracted from the RENEW branch: "at most 2 renewals"
```

**The checker:** stage 2 FAIL · edge_boundaries.csv: first difference at output line 40, expected `OK renew F1 Y1 due 2025-03-23 renewal 3`, got `ERR line 33: renew limit Y1 2`, with the hint that the limit is 3 for FAMILY.

**The unit test that catches it first:** LibraryTest.familiesRenewThreeTimesEveryoneElseTwice.
