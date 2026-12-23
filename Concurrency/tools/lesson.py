"""Shared page template for lessons 0030 and up. Content lives in tools/content/NNNN.py."""
import html,json
e=html.escape
def lab_card(n,badge,title,sub,spec,fname):
    return f'''
      <article class="lab-card" id="lab-{n}">
        <div class="lab-header">
          <div>
            <span class="lab-badge">{badge}</span>
            <h3 style="margin:8px 0 4px;">{title}</h3>
            <p style="margin:0; color:var(--text-muted); font-size:0.93rem;">{sub}</p>
          </div>
          <span class="lab-status" id="status-lab-{n}">Not Run</span>
        </div>
        <div class="callout" style="font-size:0.89rem;">{spec}</div>
        <div class="editor-wrap">
          <div class="editor-toolbar"><span>{fname}</span><span>Cmd/Ctrl + Enter to Run</span></div>
          <textarea class="code-editor" id="code-lab-{n}" spellcheck="false"></textarea>
        </div>
        <div class="lab-actions">
          <button class="btn primary" onclick="runLab({n})">▶ Run &amp; Check Tests</button>
          <button class="btn" onclick="cycleHint({n})">💡 Next Hint (<span id="hint-count-{n}">0</span>/3)</button>
          <button class="btn" onclick="toggleAnswer({n})">👁 Show Final Answer</button>
          <button class="btn" onclick="resetLab({n})">↺ Reset Starter</button>
        </div>
        <div class="test-results" id="results-lab-{n}"></div>
        <div class="drawer" id="hints-lab-{n}"></div>
        <div class="drawer" id="answer-lab-{n}"></div>
      </article>'''
def table(head, rows):
    return '<div class="table-wrap"><table><thead><tr>'+''.join(f'<th>{h}</th>' for h in head)+'</tr></thead><tbody>'+''.join('<tr>'+''.join(f'<td>{x}</td>' for x in row)+'</tr>' for row in rows)+'</tbody></table></div>'
def link(u, t):
    return f'<a href="{u}" target="_blank" rel="noopener">{t}</a>'
def S(*steps):
    """Simulator steps: (type, message, slot, slot, ...) where a slot is 'css:text' or None."""
    return [dict(type=t, msg=m, slots=[s.split(':',1) if s else None for s in sl]) for t, m, *sl in steps]
def lab(badge, title, sub, spec, file, fn, starter, hints, solution, real, tests):
    return dict(card=(badge, title, sub, spec, file), fn=fn, starter=starter, hints=hints, solution=solution, kotlin=real, tests=tests)
def guide(name, setup, milestones, tests, measure):
    li = lambda xs: ''.join(f'<li>{x}</li>' for x in xs)
    return f'''
    <section class="section" id="build-guide">
      <div class="section-tag">Build Guide · Your Own Repository</div>
      <h2>Build {name} for Real</h2>
      <p class="section-lead">The labs check your understanding with small models. This is the plan for the real project.</p>
      <div class="card"><h3 style="margin-top:0;">Setup</h3><ul class="cite-list">{li(setup)}</ul></div>
      <h3>Milestones</h3>
      {table(['Milestone','Build','Done when'], [(f'<strong>{i+1}. {a}</strong>', b, c) for i,(a,b,c) in enumerate(milestones)])}
      <div class="two-col" style="margin-top:18px;">
        <div class="card"><h3 style="margin-top:0;">Acceptance tests</h3><ul class="cite-list">{li(tests)}</ul></div>
        <div class="card"><h3 style="margin-top:0;">Measure before you claim</h3><ul class="cite-list">{li(measure)}</ul></div>
      </div>
      <div class="callout mentor"><strong>Stuck on a milestone?</strong> Ask your AI teacher to review that one milestone. Write the code yourself first: defending it in an interview depends on it.</div>
    </section>
'''
def compare(title,bad_t,bad,good_t,good):
    return f'''
      <div class="card">
        <h3 style="margin-top:0;">{title}</h3>
        <div class="two-col">
          <div>
            <div class="compare-head"><span class="tag-bad">✗ {bad_t}</span></div>
<pre>{e(bad)}</pre>
          </div>
          <div>
            <div class="compare-head"><span class="tag-good">✓ {good_t}</span></div>
<pre>{e(good)}</pre>
          </div>
        </div>
      </div>'''
def page(c):
    labs=''.join(lab_card(i+1,*l['card']) for i,l in enumerate(c['labs']))
    js_labs=',\n'.join(f"      {i+1}: {{\n        fnName: {json.dumps(l['fn'])},\n        starter: {json.dumps(l['starter'])},\n        hints: {json.dumps(l['hints'],ensure_ascii=False)},\n        solution: {json.dumps(l['solution'])},\n        kotlinEquivalent: {json.dumps(l['kotlin'],ensure_ascii=False)},\n        tests: {l['tests']}\n      }}" for i,l in enumerate(c['labs']))
    return f'''<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>{c['title']}</title>
  <link rel="stylesheet" href="../assets/concurrency-theme.css" />
</head>
<body>
  <header class="topbar">
    <div class="topbar-inner">
      <div class="top-left">
        <a class="back-link" href="../master_plan.html">← Master Plan Legend</a>
        <strong style="font-size: 0.95rem;">{c['short']}</strong>
      </div>
      <div class="status-pills">
        <a class="pill" href="../reference/{c.get("sheet","concurrency-cheat-sheet.html")}">Cheat Sheet</a>
        <span class="pill" id="pill-labs">Labs: 0 / {len(c["labs"])}</span>
        <span class="pill" id="pill-quiz">Quiz: 0 / 5</span>
        <span class="pill" id="pill-complete">In Progress</span>
      </div>
    </div>
  </header>

  <main class="container">
    <section class="hero">
      <div class="eyebrow">{c['eyebrow']}</div>
      <h1>{c['h1']}</h1>
      <p class="hero-sub">{c['sub']}</p>
      <div class="toc-row">
        <a class="toc-chip" href="#mental-model">1. Mental Model</a>
        <a class="toc-chip" href="#simulator">2. Simulator</a>
        <a class="toc-chip" href="#kotlin-examples">3. Trap vs. Pattern</a>
        <a class="toc-chip" href="#labs">4. Code Labs ({len(c["labs"])})</a>
        <a class="toc-chip" href="#quizzes">5. Quizzes (5)</a>
        <a class="toc-chip" href="#takeaways">6. Sources &amp; Follow-up</a>
      </div>
    </section>

    <section class="section" id="mental-model">
      <div class="section-tag">Part 01 · First Principles</div>
{c['model']}
    </section>

    <section class="section" id="simulator">
      <div class="section-tag">Part 02 · Simulator</div>
      <h2>{c['sim_h']}</h2>
      <p class="section-lead">{c['sim_lead']}</p>
      <div class="sim-shell">
        <div class="sim-controls">
          <div class="btn-group" id="sim-modes"></div>
          <div class="btn-group">
            <button class="btn primary" id="sim-step">Step →</button>
            <button class="btn" id="sim-reset">↺ Reset</button>
          </div>
        </div>
        <div class="sim-grid">
          <div class="lane-box">
            <div id="sim-lanes"></div>
            <div class="callout tip" id="sim-verdict" style="margin:0; font-size:0.88rem;"></div>
          </div>
          <div class="trace-log" id="sim-log"></div>
        </div>
      </div>
    </section>

    <section class="section" id="kotlin-examples">
      <div class="section-tag">Part 03 · Real Code</div>
      <h2>Trap vs. Pattern</h2>
{''.join(compare(*x) for x in c['compare'])}
{c['after_compare']}
    </section>
{c.get('extra','')}

    <section class="section" id="labs">
      <div class="section-tag">Part 04 · Code Labs</div>
      <h2>Practice (Runs in Your Browser)</h2>
      <p class="section-lead">The labs use JavaScript so they run offline. They check the logic, not real thread timing.</p>{labs}
      <div class="callout mentor"><strong>Now do it with real threads:</strong> {c['practice']}</div>
    </section>

    <section class="section" id="quizzes">
      <div style="display:flex; justify-content:space-between; align-items:flex-end; flex-wrap:wrap; gap:12px;">
        <div>
          <div class="section-tag">Part 05 · Check Yourself</div>
          <h2 style="margin-bottom:4px;">Quizzes</h2>
        </div>
        <button class="btn" onclick="resetQuizzes()">↺ Reset All Quizzes</button>
      </div>
      <div id="quiz-container" style="margin-top:20px;"></div>
    </section>

    <section class="section" id="takeaways">
      <div class="section-tag">Part 06 · Sources &amp; Next Step</div>
      <h2>Primary Sources</h2>
      <div class="card">
        {c['sources']}
        <div class="callout mentor" style="margin-bottom:0;">
          <strong>Something unclear?</strong> Ask your AI teacher a follow-up question, for example {c['ask']}.
        </div>
      </div>
      <div class="footer-nav"></div>
    </section>
  </main>

  <script src="../assets/lesson-engine.js"></script>
  <script>
    const SIM = {json.dumps(c['sim'],ensure_ascii=False,indent=2)};
    let simMode = Object.keys(SIM)[0];
    let simIdx = 0;

    function resetSim() {{
      simIdx = 0;
      document.getElementById('sim-lanes').innerHTML = SIM[simMode].lanes.map((name, i) =>
        `<div class="lane-row"><div class="lane-label"><span>${{escapeHtml(name)}}</span></div><div class="timeline-track" id="lane-${{i}}"></div></div>`
      ).join('');
      document.getElementById('sim-log').innerHTML = '<div class="trace-line">Predict what happens, then click Step →</div>';
      document.getElementById('sim-verdict').textContent = `Step 0 / ${{SIM[simMode].steps.length}}`;
    }}

    function stepSim() {{
      const sc = SIM[simMode];
      if (simIdx >= sc.steps.length) return;
      const step = sc.steps[simIdx++];
      step.slots.forEach((slot, i) => {{
        if (!slot) return;
        const el = document.createElement('div');
        el.className = `slot ${{slot[0]}}`;
        el.textContent = slot[1];
        document.getElementById(`lane-${{i}}`).appendChild(el);
      }});
      const line = document.createElement('div');
      line.className = `trace-line ${{step.type || ''}}`;
      line.textContent = `[${{simIdx}}] ${{step.msg}}`;
      document.getElementById('sim-log').appendChild(line);
      document.getElementById('sim-verdict').textContent =
        simIdx === sc.steps.length ? sc.verdict : `Step ${{simIdx}} / ${{sc.steps.length}}`;
    }}

    document.getElementById('sim-modes').innerHTML = Object.keys(SIM).map((key) =>
      `<button class="btn ${{key === simMode ? 'active' : ''}}" data-mode="${{key}}">${{escapeHtml(SIM[key].label)}}</button>`
    ).join('');
    document.querySelectorAll('#sim-modes button').forEach((btn) => btn.addEventListener('click', () => {{
      document.querySelectorAll('#sim-modes button').forEach((b) => b.classList.toggle('active', b === btn));
      simMode = btn.dataset.mode;
      resetSim();
    }}));
    document.getElementById('sim-step').addEventListener('click', stepSim);
    document.getElementById('sim-reset').addEventListener('click', resetSim);
    resetSim();

    const LABS = {{
{js_labs}
    }};

    const QUIZZES = {json.dumps(c['quizzes'],ensure_ascii=False,indent=2)};

    ConcurrencyEngine.initLessonPage({{ storageKey: '{c['key']}', labs: LABS, quizzes: QUIZZES }});
  </script>
</body>
</html>
'''
def q(stem,code,opts,correct,why):
    return dict(stem=stem,code=code,options=opts,correct=correct,why=[("CORRECT" if i==correct else "WRONG")+f" ({'ABCD'[i]}): "+w for i,w in enumerate(why)])


def exam(c):
    li = lambda xs: ''.join(f'<li>{x}</li>' for x in xs)
    return f'''<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>{c['title']}</title>
  <link rel="stylesheet" href="../assets/concurrency-theme.css" />
</head>
<body>
  <header class="topbar"><div class="topbar-inner">
    <div class="top-left"><a class="back-link" href="../master_plan.html">← Master Plan Legend</a><strong style="font-size:0.95rem;">{c['title']}</strong></div>
    <div class="status-pills"><span class="pill" id="pill-quiz"></span><span class="pill" id="pill-complete"></span></div>
  </div></header>
  <main class="container">
    <section class="hero"><div class="eyebrow">Checkpoint</div><h1>{c['title']}</h1><p class="hero-sub">{c['lead']}</p></section>
    <section class="section" id="quizzes">
      <div style="display:flex; justify-content:space-between; align-items:flex-end; flex-wrap:wrap; gap:12px;"><h2 style="margin-bottom:4px;">Part 1: Questions</h2><button class="btn" onclick="resetQuizzes()">↺ Start Over</button></div>
      <div id="quiz-container" style="margin-top:20px;"></div>
    </section>
    <section class="section">
      <h2>Part 2: Say It Out Loud</h2>
      <div class="card"><p style="margin-top:0;">Answer as you would in an interview. Then ask your AI teacher to grade what you said.</p><ol>{li(c['aloud'])}</ol></div>
      <h2>Part 3: Real Code</h2>
      <div class="card"><p style="margin:0;">{c['kotlin']}</p></div>
      <div class="callout tip">{c['after']}</div>
    </section>
  </main>
  <script src="../assets/lesson-engine.js"></script>
  <script>
    const LABS = {{}};
    const QUIZZES = {json.dumps(c['quizzes'],ensure_ascii=False,indent=2)};
    ConcurrencyEngine.initLessonPage({{ storageKey: '{c['key']}', labs: LABS, quizzes: QUIZZES }});
  </script>
</body>
</html>
'''
