#!/usr/bin/env python3
"""python3 tools/build.py [0030 ...]  Build the named content files, then refresh navigation and the master plan."""
import importlib.util, os, re, sys
T = os.path.dirname(os.path.abspath(__file__)); B = os.path.dirname(T) + '/'
sys.path.insert(0, T)
from lesson import page, exam
from path import NAMES, STAGES
from cards import CARDS
read = lambda p: open(p).read()
def write(p, s): open(p, 'w').write(s)
def sub(rx, new, s):
    s, n = re.subn(rx, lambda m: new, s, flags=re.S); assert n >= 1, rx; return s
def content(n, folder='content'):
    spec = importlib.util.spec_from_file_location('c' + n, f'{T}/{folder}/{n}.py')
    m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m); return m.C

for n in sys.argv[1:]:
    c = content(n); write(f"{B}lessons/{n}-{c['slug']}.html", page(c))

exams = {}
for f in sorted(os.listdir(T + '/exams')):
    if f.endswith('.py'):
        c = content(f[:-3], 'exams'); write(f"{B}exams/{c['slug']}.html", exam(c)); exams[f[5]] = f"exams/{c['slug']}.html"

files = {f[:4]: f for f in os.listdir(B + 'lessons') if f.endswith('.html')}
order = [k for _, ids, _ in STAGES for k in ids.split()]
assert len(order) == len(set(order)) and set(order) == set(files) == set(NAMES), set(order) ^ set(files) ^ set(NAMES)
for i, k in enumerate(order):
    prev = f'<a class="btn" href="{files[order[i-1]]}">← {NAMES[order[i-1]]}</a>\n        ' if i else ''
    nxt = (f'<a class="btn primary" href="{files[order[i+1]]}">Next: {NAMES[order[i+1]]} →</a>' if i + 1 < len(order)
           else '<a class="btn primary" href="../master_plan.html">Finished: back to the Master Plan →</a>')
    p = B + 'lessons/' + files[k]
    write(p, sub(r'<div class="footer-nav">.*?</div>', f'<div class="footer-nav">\n        {prev}<a class="btn" href="../master_plan.html">Master Plan (step {i+1} of {len(order)})</a>\n        {nxt}\n      </div>', read(p)))

M = B + 'master_plan.html'; s = read(M)
grid, at = '', 1
for title, ids, check in STAGES:
    ids = ids.split()
    li = ''.join(f'<li value="{at+i}"><a href="lessons/{files[k]}">{NAMES[k]}</a></li>' for i, k in enumerate(ids)); at += len(ids)
    ex = exams.get(title[6]); check += f' <a href="{ex}">Take the stage exam →</a>' if ex else ''
    grid += f'        <div class="legend-card">\n          <span class="legend-num">{title}</span>\n          <ol>{li}</ol>\n          <p>{check}</p>\n        </div>\n'
s = sub(r'<div class="path-grid">.*?(?=\n      <div class="legend-card" style="margin-top:16px;">)', f'<div class="path-grid">\n{grid}      </div>', s)

built = {f[:4]: content(f[:4]) for f in os.listdir(T + '/content') if f.endswith('.py')}
info = {**CARDS, **built}
count = lambda n: (len(built[n]['labs']), len(built[n]['quizzes'])) if n in built else (3, 5)
cards = ''
for title, ids, _ in STAGES:
    cards += f'''      <div class="phase-block">
        <div class="phase-header"><h3 class="phase-title">{title.title().replace('Jvm', 'JVM')}</h3></div>
        <div class="lesson-grid">
'''
    for n in ids.split():
        c = info[n]; labs, quiz = count(n); name = NAMES[n].split(':')[0]
        cards += f'''          <article class="lesson-card is-live" data-tags="{c['tags']}" data-storage="{c['key']}" data-labs="{labs}" data-quiz="{quiz}">
            <div>
              <div class="lesson-top"><span class="lesson-id">STEP {order.index(n)+1} · {name.upper()}</span><div style="display:flex;gap:6px;"><span class="badge live js-status">● LIVE</span><span class="badge android">{c['badge']}</span></div></div>
              <h4>{c['h1']}</h4>
              <p class="lesson-summary">{c['summary']}</p>
            </div>
            <div class="lesson-footer"><span class="js-meta" style="color:var(--text-muted);font-family:var(--mono);">{labs} Lab{'s' * (labs != 1)} · {quiz} Questions</span><a class="btn-link" href="lessons/{files[n]}">Open →</a></div>
          </article>
'''
    cards += '        </div>\n      </div>\n'
s = sub(r'<!-- CARDS:START -->.*?<!-- CARDS:END -->', f'<!-- CARDS:START -->\n{cards}      <!-- CARDS:END -->', s)
total = len(order)
nlabs, nquiz = map(sum, zip(*map(count, order)))
nquiz += sum(len(content(f[:-3], 'exams')['quizzes']) for f in os.listdir(T + '/exams') if f.endswith('.py'))
for rx, new in [(r'\d+ \+ 2 Bridges', f'{total-6} + 2 Bridges'), (r'\d+ Labs</div>', f'{nlabs} Labs</div>'), (r'\d+ Questions</div>', f'{nquiz} Questions</div>'),
                (r'all \d+ modules', f'all {total} modules'), (r'0 / \d+ modules', f'0 / {total} modules'), (r'\d+ interactive HTML', f'{total} interactive HTML')]:
    s = sub(rx, new, s)
write(M, s)
print('built', sys.argv[1:], '| modules', total)
