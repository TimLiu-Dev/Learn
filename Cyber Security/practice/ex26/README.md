# ex26: from 8 warnings to a plan (Lesson 26)

Work in `practice/ex26`. You need only Python 3.

## Part 1: triage

1. **By hand.** Look at the three files in `data/`. Which warnings would you work on today? Write it down.
2. **Run** the tool: `python3 starter/triage.py`. Compare it with your list. What annoys you?
3. **Test:** `python3 judge.py`
4. **Repair** `starter/triage.py`. The comment describes the rules.
5. **Compare** with `solution/triage.py`, and run it: `python3 solution/triage.py`

**Think:** one decision in `decisions.json` has the note "Seemed fine at the time". Why does the tool ignore it today, and what would a good note look like?

## Part 2: checksums for Gradle

1. Copy a small Gradle project of yours to a new folder.
2. `./gradlew --write-verification-metadata sha256 build` creates `gradle/verification-metadata.xml`.
3. Change four characters of one checksum in this file, as if the library had been replaced. Build again. You should see something like this:

```
> Dependency verification failed for configuration ':compileClasspath'
  One artifact failed verification: slf4j-api-2.0.17.jar (org.slf4j:slf4j-api:2.0.17) from repository MavenRepo
  This can indicate that a dependency has been compromised. Please carefully verify the checksums.
```

4. **Think:** Gradle wrote down the checksums from the first download. What if this first file was already malicious?

## Part 3: optional, with real data

`osv-scanner scan source -r .` ([installation](https://google.github.io/osv-scanner/)) checks a project against the OSV database. Apply your rules to the result.

**Portfolio:** the tool with its tests, and `findings/ex26.md` with the rules of your team: when is "today", when is "this month", and who may accept a risk for how long?
