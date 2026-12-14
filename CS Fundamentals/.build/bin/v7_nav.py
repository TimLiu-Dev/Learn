# usage: python3 v7_nav.py : rewire prev/next links of existing lessons to the v7 lessons (L58, L59) and mini projects M1–M7.
# Edits the built lesson and every source that carries its nav (tpl/00NN.html, lNN/*src*.html).
import re, glob, os
W = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
NEW = {
    'L58': ('0058-software-architecture.html', 'L58 · Software Architecture'),
    'L59': ('0059-shipping-safely.html', 'L59 · Shipping Safely'),
    'M1': ('../projects/m1-budget-cli.html', 'M1 · Budget CLI'),
    'M2': ('../projects/m2-search-engine.html', 'M2 · Mini Search Engine'),
    'M3': ('../projects/m3-performance-clinic.html', 'M3 · Performance Clinic'),
    'M4': ('../projects/m4-job-runner.html', 'M4 · Parallel Job Runner'),
    'M5': ('../projects/m5-chat-server.html', 'M5 · Chat Server'),
    'M6': ('../projects/m6-ledger.html', 'M6 · The Ledger That Never Loses a Cent'),
    'M7': ('../projects/m7-legacy-rescue.html', 'M7 · Legacy Rescue'),
}
# (existing lesson, 'prev'|'next', new page): the study order puts each project right after its lesson.
PAIRS = [(15, 'next', 'M1'), (48, 'prev', 'M1'), (51, 'next', 'M2'), (52, 'prev', 'M2'),
         (25, 'next', 'M3'), (26, 'prev', 'M3'), (29, 'next', 'M4'), (30, 'prev', 'M4'),
         (55, 'next', 'M5'), (34, 'prev', 'M5'), (56, 'next', 'M6'), (37, 'prev', 'M6'),
         (40, 'next', 'L58'), (41, 'prev', 'M7'), (43, 'next', 'L59'), (57, 'prev', 'L59')]

def files_for(n):
    fs = glob.glob(f'{W}/lessons/{n:04d}-*.html') + [f'{W}/.build/tpl/{n:04d}.html']
    fs += [f for f in glob.glob(f'{W}/.build/l{n}/*.html') if 'src' in os.path.basename(f)]
    return [f for f in fs if os.path.exists(f)]

def link(side, m):
    href, title = NEW[m]
    return f'<a href="{href}">← {title}</a>' if side == 'prev' else f'<a href="{href}">{title} →</a>'

for n, side, m in PAIRS:
    for f in files_for(n):
        s = open(f).read()
        nav = re.search(r'<div class="lesson-nav">(.*?)</div>', s, re.S)
        if not nav:
            continue
        anchors = re.findall(r'<a href="[^"]*">[^<]*</a>|<span[^>]*>[^<]*</span>', nav.group(1))
        assert len(anchors) == 2, (f, anchors)
        i = 0 if side == 'prev' else 1
        new_block = nav.group(0).replace(anchors[i], link(side, m), 1)
        if new_block != nav.group(0):
            s = s[:nav.start()] + new_block + s[nav.end():]
            open(f, 'w').write(s)
            print(f'L{n} {side} -> {m}: {os.path.relpath(f, W)}')
