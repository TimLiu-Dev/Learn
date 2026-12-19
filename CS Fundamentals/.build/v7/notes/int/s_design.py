from lib import *
R=[('    <tr><td>IntelliJ (macOS)</td><td><code>⌃T</code> menu · <code>⇧F6</code> · <code>⌘⌥M</code> · <code>⌘⌥V</code></td></tr>\n',''),
 (' · <a href="https://www.jetbrains.com/help/idea/reference-keymap-mac-default.html">IntelliJ keymap</a>',''),
 ('MINOR · <code>fix:</code> PATCH; reset to the right</td></tr>','MINOR · <code>fix:</code> PATCH; reset to the right (rules: '+L(25,'#p3b')+')</td></tr>')]
core=[
sec('Legacy code &amp; tech debt (L37, L38)',[
 ('Seam','a place to change behaviour without editing there: parameter, interface, override'),
 ('Sprout','new logic in a new, tested function/class; old code just calls it'),
 ('Wrap','rename the old method; a new one with the old name calls it + the new behaviour'),
 ('Strangler fig','route one path at a time to new code behind a facade; delete the old when unused'),
 ('Tech debt','Fowler’s quadrant: reckless/prudent × deliberate/inadvertent; prudent + deliberate = written down, scheduled'),
 ('Ports &amp; adapters','core owns the interfaces (ports); DB/HTTP/CLI adapters implement them'),
],L(37)+' · '+L(38)+' · Feathers, <em>Working Effectively with Legacy Code</em> · <a href="https://martinfowler.com/bliki/TechnicalDebtQuadrant.html">TechnicalDebtQuadrant</a> · <a href="https://martinfowler.com/bliki/StranglerFigApplication.html">StranglerFig</a>'),
sec('More patterns &amp; AI as a colleague (L39, L40)',[
 ('State','one object per state (Kotlin: sealed class + <code>when</code>); illegal transitions can’t compile'),
 ('Command','an action as an object: queue, log, undo'),
 ('Template Method','base class fixes the steps, subclasses fill gaps; Kotlin: pass a function'),
 ('Null Object','a do-nothing implementation instead of null checks'),
 ('Delegate · verify · own','write “done” (a failing test) first; narrow scope; you own the merge'),
 ('AI diff ★','read tests first: loosened asserts, new <code>@Disabled</code>, deleted tests, unasked changes'),
 ('New dependency ★','exists on Maven Central under the project’s real group (slopsquatting)'),
],L(39)+' · '+L(40)+' · <a href="https://refactoring.guru/design-patterns/state">refactoring.guru</a> · <a href="https://www.usenix.org/conference/usenixsecurity25/presentation/spracklen">Spracklen et al. 2025</a>'),
sec('Software architecture (L58)',[
 ('Dependency rule','source dependencies point at the rules (domain ← app)'),
 ('Fences','Kotlin <code>internal</code> = Gradle module · <code>implementation</code> deps · architecture test over class files'),
 ('Bounded context','one word, two models (Book vs ShelfCopy), translated by an anti-corruption layer'),
 ('Value object / entity','equal by value, immutable, valid on creation · equal by id'),
 ('Aggregate','load/save whole, version-checked; one per transaction; reference others by id'),
 ('Modular monolith first','microservices pay for team, scaling and size problems'),
 ('Events','queued event bus delivers in publish order; save to DB + publish needs an outbox ★'),
 ('ADR','Title · Status · Context · Decision · Consequences; reversed → superseded, never deleted'),
],L(58)+' · <a href="https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html">Clean Architecture</a> · <a href="https://martinfowler.com/bliki/BoundedContext.html">BoundedContext</a> · <a href="https://microservices.io/patterns/data/transactional-outbox.html">Transactional outbox</a> · <a href="https://adr.github.io/">adr.github.io</a>'),
]
apply('design-and-clean-code.html',core,[],R,kicker_add=' and '+L(58))
