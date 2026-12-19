from lib import *
R=[('<tr><td>Never</td><td><code>catch (Exception)</code> "just in case"; empty catch blocks</td></tr>',
 '<tr><td>Never</td><td><code>catch (Exception)</code> "just in case"; empty catch blocks</td></tr>\n    <tr><td>Log or rethrow ★</td><td>one, never both: double logging hides the real handler</td></tr>'),
 ('<tr><td>Never</td><td>rely on test order, the clock, or <code>HashMap</code> order</td></tr>',
 '<tr><td>Never</td><td>rely on test order, the clock, or <code>HashMap</code> order</td></tr>\n    <tr><td>Flaky test ★</td><td>passes and fails on the same code: pin time with <code>Clock.fixed(instant, ZoneOffset.UTC)</code>, no sleeps</td></tr>'),
 ('<tr><td>CLI</td><td><code>javac -g</code>',
 '<tr><td>Attach</td><td><code>-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=127.0.0.1:5005</code> → Remote JVM Debug · Gradle: <code>--debug-jvm</code></td></tr>\n    <tr><td>CLI</td><td><code>javac -g</code>')]
apply('errors-testing-debugging.html',[],[sec('Fuzzing &amp; formal methods (%s)'%E(27),[
 ('Fuzz target','bytes → your API; expected exceptions caught, any other <code>Throwable</code> = finding'),
 ('Coverage-guided','keep inputs that reach new branches (the corpus); mutate them'),
 ('Jazzer','<code>@FuzzTest void f(FuzzedDataProvider d)</code>; replays the corpus as a normal test'),
 ('Minimise','delta debugging (ddmin) / shrinking → smallest failing input'),
 ('Differential','two implementations, same input, outputs must agree'),
 ('Model checking','BFS over every reachable state → shortest counterexample trace'),
 ('TLA+ / TLC','<code>Init</code>, <code>Next</code>, invariants; TLC checks all states of a small model'),
],'<a href="https://github.com/CodeIntelligenceTesting/jazzer">Jazzer</a> · <a href="https://www.st.cs.uni-saarland.de/papers/tse2002/">Zeller &amp; Hildebrandt 2002</a> · <a href="https://lamport.azurewebsites.net/tla/tla.html">TLA+</a>')],R,
 kicker_add=', plus elective '+E(27))

R=[('<tr><td>Raw types</td><td>don\'t exist</td><td><code>List</code> = unchecked; never use (EJ 26)</td></tr>',
 '<tr><td>Raw types</td><td>don\'t exist</td><td><code>List</code> = unchecked; never use (EJ 26)</td></tr>\n    <tr><td>Never null</td><td><code>T &amp; Any</code> (definitely non-nullable)</td><td><code>@NonNull T</code> (annotation only)</td></tr>'),
 ('<tr><td>Capture ★</td><td>may modify a <code>var</code> (boxed in <code>Ref</code>)</td><td>locals must be effectively final</td></tr>',
 '<tr><td>Capture ★</td><td>may modify a <code>var</code> (boxed in <code>Ref</code>)</td><td>locals must be effectively final</td></tr>\n    <tr><td>Checked in a lambda ★</td><td>no checked exceptions</td><td>catch, rethrow <code>new UncheckedIOException(e)</code></td></tr>')]
apply('generics-and-functions.html',[],[sec('Validation &amp; Result (%s)'%E(8),[
 ('Fail fast','chain with <code>flatMap</code>: stops at the first error'),
 ('Accumulate','validate fields independently, collect every error, then combine'),
 ('Kotlin <code>Result</code> ★','failure is a <code>Throwable</code> only; no <code>flatMap</code>: write your own sealed type'),
],'<a href="https://kotlinlang.org/api/core/kotlin-stdlib/kotlin/-result/">Kotlin Result</a> · '+E(8))],R,kicker_add=', plus elective '+E(8))
