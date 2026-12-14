# system_clock_leak

Applies to: `solution_java/src/main/java/libsys/application/Reports.java` (copy this folder's `src/` over a copy of `solution_java`).

**The mistake.** The summary counts overdue loans against LocalDate.now(), the system clock, instead of the --today date the use case was given. Every loan in the test data is 'overdue' by the real calendar.

**The change:**

```diff
- long overdue = library.loans().stream().filter(l -> today.isAfter(l.due())).count();
+ long overdue = library.loans().stream().filter(l -> LocalDate.now().isAfter(l.due())).count();
```

**The checker:** stage 2 FAIL · medium_1002.csv: first difference at output line 1863, expected `loans open 4, overdue 3`, got `loans open 4, overdue 4`, with the hint to find the last LocalDate.now(). (Stage 1 passes: the small files happen to have no loan that is overdue by the real calendar but not by --today. That's why the golden master needs many inputs, and why the unit test is the better net here.)

**The unit test that catches it first:** BatchServiceTest.everyDateComesFromTheInjectedClockNotTheSystemClock (the 2025-01-10 run).
