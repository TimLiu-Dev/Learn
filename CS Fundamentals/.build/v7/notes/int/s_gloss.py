from lib import *
import html, collections
exec(open('gloss_data.py').read())
PRJ={f.split('-')[0]:f for f in os.listdir(ROOT+'/projects') if f.endswith('.html')}
def link(tok):
    if tok[0]=='L': return L(int(tok[1:]))
    if tok[0]=='E': return E(int(tok[1:]))
    if tok[0]=='M': return '<a href="../projects/%s">%s</a>'%(PRJ['m'+tok[1:]],tok)
rows=[]
for line in G.strip().split('\n'):
    t,d,w=[x.strip() for x in line.split('|')]
    rows.append((re.sub(r'^[^0-9A-Za-z]+','',t).lower(),t,d,w))
rows.sort()
groups=collections.OrderedDict()
for k,t,d,w in rows:
    g='0–9' if k[0].isdigit() else k[0].upper()
    groups.setdefault(g,[]).append((t,d,w))
secs=[]
for g,items in groups.items():
    tr='\n'.join('    <tr><td><b>%s</b></td><td>%s</td><td>%s</td></tr>'%(html.escape(t,False),html.escape(d,False),' '.join(link(x) for x in w.split())) for t,d,w in items)
    secs.append('<section id="g-%s">\n  <h2>%s</h2>\n  <table>\n%s\n  </table>\n</section>'%('0' if g=='0–9' else g.lower(),g,tr))
nav=' · '.join('<a href="#g-%s">%s</a>'%('0' if g=='0–9' else g.lower(),g) for g in groups)
page='''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Glossary</title>
<link rel="stylesheet" href="../assets/course.css">
</head>
<body>
<main class="sheet-page">
<div class="kicker">CS Fundamentals · Reference · every lesson, project and elective</div>
<h1>Glossary</h1>
<p class="subtitle">%d terms, one line each, in the wording the lessons use. The last column links to where each term is taught: L = core lesson, M = mini project, E = elective.</p>
<p class="from">%s</p>

<div class="sheet">
%s
</div>
</main>
</body>
</html>
'''%(len(rows),nav,'\n'.join(secs))
open(REF+'glossary.html','w').write(page); print(len(rows),'terms', len(groups),'groups')
