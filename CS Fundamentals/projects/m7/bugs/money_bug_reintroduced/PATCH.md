# money_bug_reintroduced

Applies to: `solution_java/src/main/java/libsys/domain/Money.java` (copy this folder's `src/` over a copy of `solution_java`).

**The mistake.** A 'simplification' of Money.parse brings back the legacy's double: 4.35 becomes 434 cents again. A fixed bug, reintroduced by a refactor that "simplified" the code.

**The change:**

```diff
- int dot = text.indexOf('.');
- if (dot < 0) {
-     return Optional.of(new Money(Long.parseLong(text) * 100));
- }
- String fraction = (text.substring(dot + 1) + "0").substring(0, 2);
- return Optional.of(new Money(Long.parseLong(text.substring(0, dot)) * 100 + Long.parseLong(fraction)));
+ // simpler!
+ return Optional.of(new Money((long) (Double.parseDouble(text) * 100)));
```

**The checker:** stage 2 FAIL · medium_1002.csv: first difference at output line 519, expected `OK waive M0039 0.29 balance 6.54`, got `OK waive M0039 0.28 balance 6.55`. Stages 1-3 accept the legacy's PAY bug, but WAIVE always parsed exactly in the legacy, and both commands now share Money.parse, so breaking it breaks WAIVE too and stage 2 notices before stage 4 does. (On its own, the PAY side fails stage 4's MONEY check.)

**The unit test that catches it first:** MoneyTest.parsesDecimalAmountsExactly.
