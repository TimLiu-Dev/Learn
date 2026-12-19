from lib import *
apply('shell.html',[sec('Processes, links &amp; ops commands (L53)',[
 ('fork + exec','shell forks a copy, the child execs the program; <code>exec cmd</code> replaces the shell'),
 ('PID 1 ★','entrypoint script: <code>exec java …</code> so the JVM gets SIGTERM'),
 ('Zombie / orphan','exited, parent hasn’t waited (<code>Z</code>) · parent died → adopted by PID 1'),
 ('inode','metadata + data blocks; a name is a directory entry → inode (<code>ls -i</code>)'),
 ('Hard link','<code>ln a b</code>: second name, same inode; data lives until the last name goes'),
 ('Symlink','<code>ln -s target name</code>: a file holding a path; can dangle'),
 ('Atomic switch ★','<code>ln -s v2 next &amp;&amp; mv -h next current</code> (GNU: <code>mv -T</code>)'),
 ('Who / what','<code>lsof -i :8080</code> · <code>top -o cpu</code> · <code>df -h</code> · <code>du -sh *</code>'),
 ('Logs','<code>tail -f app.log</code> · <code>less +F</code> (Ctrl-C to scroll, <code>F</code> to follow)'),
],L(53)+' · <a href="https://man7.org/linux/man-pages/man2/fork.2.html">fork(2)</a> · <a href="https://man7.org/linux/man-pages/man7/inode.7.html">inode(7)</a> · <a href="https://docs.docker.com/reference/dockerfile/#entrypoint">Dockerfile ENTRYPOINT</a>')])

# kotlin-java-basics
R=[('<tr><td>Normalize</td>','<tr><td>Normalize (deep dive)</td>'),
   ('<tr><td>Graphemes</td>','<tr><td>Graphemes (deep dive)</td>'),
   ('<tr><td>Money</td><td><code>Long</code> cents, or <code>BigDecimal("0.10")</code> (from a String!)</td></tr>',
    '<tr><td>Money</td><td><code>Long</code> cents, or <code>BigDecimal("0.10")</code> (from a String!)</td></tr>\n    <tr><td>Divide money ★</td><td><code>a.divide(b, 2, RoundingMode.HALF_EVEN)</code>; no scale → 1/3 throws</td></tr>\n    <tr><td>NaN, −0.0 ★</td><td><code>NaN == NaN</code> false, <code>0.0 == -0.0</code> true; boxed <code>equals</code> says the opposite</td></tr>')]
apply('kotlin-java-basics.html',[],[sec('Kotlin Multiplatform &amp; Wasm (%s)'%E(19),[
 ('Source sets','<code>commonMain</code> (no JVM APIs) → <code>jvmMain</code> · <code>wasmJsMain</code> …; tests in <code>commonTest</code>'),
 ('expect / actual','<code>expect fun now(): Long</code> in common, one <code>actual</code> per target'),
 ('Java callers','top-level <code>f</code> in Money.kt → <code>MoneyKt.f()</code>; rename with <code>@file:JvmName</code>'),
 ('<code>internal</code> ★','public in bytecode (mangled name): Java can still call it'),
 ('Test all targets ★','<code>./gradlew allTests</code> or <code>build</code>, not just <code>jvmTest</code>'),
 ('Wasm','WasmGC: GC’d structs, no bundled allocator · integers in LEB128 (7 bits/byte, top bit = more)'),
],'<a href="https://kotlinlang.org/docs/multiplatform/multiplatform-discover-project.html">KMP project structure</a> · <a href="https://kotlinlang.org/docs/java-to-kotlin-interop.html">Kotlin from Java</a> · <a href="https://webassembly.github.io/spec/core/binary/values.html">Wasm binary values</a>')],R,
 kicker_add=', with notes from '+L(2)+' and '+L(5)+', plus elective '+E(19))

# classes-and-types
R=[('<h2>Value classes</h2>','<h2>Data carriers</h2>'),
 ('<tr><td>Rule ★</td><td colspan="2">override <code>equals</code> ⇒ override <code>hashCode</code>; copies are shallow</td></tr>',
  '<tr><td>Rule ★</td><td colspan="2">override <code>equals</code> ⇒ override <code>hashCode</code>; copies are shallow</td></tr>\n    <tr><td>Value class</td><td><code>@JvmInline value class Cents(val v: Long)</code>: one field, usually unboxed</td><td>none yet: a <code>record</code></td></tr>\n    <tr><td>Comparable ★</td><td colspan="2">consistent with equals: <code>compareTo == 0</code> ⇔ <code>equals</code> (BigDecimal 2.0 vs 2.00 isn’t)</td></tr>'),
 ('<tr><td>Factory only</td><td><code>class T private constructor(…)</code></td><td><code>private T(…)</code> + static factory</td></tr>',
  '<tr><td>Factory only</td><td><code>class T private constructor(…)</code></td><td><code>private T(…)</code> + static factory</td></tr>\n    <tr><td>Nested / inner</td><td><code>class B</code> (no outer ref) · <code>inner class B</code></td><td><code>static class B</code> · <code>class B</code> holds outer ★</td></tr>')]
apply('classes-and-types.html',[],[],R)

# cli-git
R=[('<tr><td><code>git log --oneline</code></td><td>History, one line per commit</td></tr>',
 '<tr><td><code>git log --oneline</code></td><td>History, one line per commit</td></tr>\n    <tr><td><code>git restore f</code></td><td>Throw away unstaged edits to f ★ (gone for good)</td></tr>\n    <tr><td><code>git restore --staged f</code></td><td>Unstage f, keep the edits</td></tr>\n    <tr><td><code>git commit --amend</code></td><td>Redo the last commit (only before pushing)</td></tr>\n    <tr><td><code>gh repo create katas --private --source=. --remote=origin --push</code></td><td>Private GitHub remote + first push</td></tr>')]
apply('cli-git-cheatsheet.html',[],[],R)
