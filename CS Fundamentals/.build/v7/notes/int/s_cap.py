from lib import *
R=[('<tr><td>Create</td><td colspan="2"><code>201</code> + <code>Location: /books/1</code></td></tr>',
 '<tr><td>Create</td><td colspan="2"><code>201</code> + <code>Location: /books/1</code></td></tr>\n    <tr><td>Evolve</td><td colspan="2">additive changes only; clients are tolerant readers (ignore unknown fields)</td></tr>\n    <tr><td>Retire ★</td><td colspan="2"><code>Deprecation: @1798761600</code> · <code>Sunset:</code> IMF-fixdate · <code>Link: &lt;docs&gt;; rel="deprecation"</code></td></tr>'),
 ('<tr><td>Contract test</td><td colspan="2">one abstract suite, run on the fake and on SQLite</td></tr>',
  '<tr><td>Contract test</td><td colspan="2">provider side: one abstract suite, run on the fake and on SQLite · consumer-driven: clients’ recorded fixtures replayed against Shelf (Pact)</td></tr>'),
 ('<tr><td>Config</td><td><code>System.getenv()</code> + defaults</td><td><code>Config.fromEnv(System.getenv())</code></td></tr>',
  '<tr><td>Config</td><td><code>System.getenv()</code> + defaults</td><td><code>Config.fromEnv(System.getenv())</code></td></tr>\n    <tr><td>Migrations</td><td colspan="2">L59 runner: <code>schema_version</code>, checksums; never edit a shipped migration</td></tr>\n    <tr><td>Probes ★</td><td colspan="2"><code>/live</code> never checks the DB · <code>/ready</code> → 503 when the DB is down</td></tr>\n    <tr><td>Load test ★</td><td colspan="2">fixed-rate, not closed loop: avoid coordinated omission</td></tr>'),
 ('<th>Spring Boot 4.1</th>','<th>Spring Boot 4.x</th>'),
 ('<tr><td>Build it?</td>',
  '<tr><td>Senior habits</td><td>PR: what, then why · label “Nit:” · blameless postmortems · forecasts as ranges</td></tr>\n    <tr><td>Build it?</td>'),
 ('<div class="kicker">CS Fundamentals · Reference · from ','<div class="kicker">CS Fundamentals · Reference · from '+L(44)+', '),
]
apply('capstone.html',[],[],R)
