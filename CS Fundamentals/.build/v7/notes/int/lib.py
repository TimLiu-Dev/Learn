import os, re
ROOT="/Users/tl/Documents/Learns/CS Fundamentals"
REF=ROOT+"/reference/"
LES={f.split('-')[0]:f for f in os.listdir(ROOT+"/lessons") if re.match(r'(\d{4}|e\d\d)-',f)}
def L(n,anchor=''):
    k='%04d'%n if isinstance(n,int) else n
    return '<a href="../lessons/%s%s">%s</a>'%(LES[k],anchor,('L%d'%n) if isinstance(n,int) else n.upper())
def E(n): return L('e%02d'%n)
def sec(title, rows, src, head=None):
    title=re.sub(r'<a [^>]*>|</a>','',title)
    out=['<section>','  <h2>%s</h2>'%title,'  <table>']
    if head: out.append('    <tr><th></th><th class="kt">Kotlin</th><th class="jv">Java</th></tr>')
    for r in rows:
        if len(r)==2: out.append('    <tr><td>%s</td><td>%s</td></tr>'%r)
        else: out.append('    <tr><td>%s</td><td>%s</td><td>%s</td></tr>'%r)
    out+=['  </table>','  <div class="from">source: %s</div>'%src,'</section>']
    return '\n'.join(out)
ELEC_HEAD='\n<div class="kicker" style="margin-top:1.6rem">Electives · optional deep dives: use these only if you took the elective</div>\n<div class="sheet">\n'
def apply(name, core=(), elect=(), repl=(), kicker_add=None):
    p=REF+name; t=open(p).read()
    if '<!--v7-->' in t: print(name,'already done'); return
    for a,b in repl:
        assert t.count(a)==1, (name,a[:60],t.count(a)); t=t.replace(a,b)
    end='</div>\n</main>'
    i=t.rfind(end); assert i>0, name
    ins='\n'.join(core)+'\n' if core else ''
    t=t[:i]+ins+'</div>\n'+((ELEC_HEAD+'\n'.join(elect)+'\n</div>\n') if elect else '')+'<!--v7-->\n</main>'+t[i+len(end):]
    if kicker_add:
        k=re.search(r'(<div class="kicker">)(.*?)(</div>)',t); t=t[:k.end(2)]+kicker_add+t[k.end(2):]
    open(p,'w').write(t); print(name,'ok')
def part(name): return open(ROOT+'/.build/refparts/'+name).read().strip()
