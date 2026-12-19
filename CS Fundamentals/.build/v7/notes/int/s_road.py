import re
from lib import REF
p=REF+'roadmap.html'; t=open(p).read()
assert '<!--STATS-->' in t, 'already done?'
C=lambda s: '<code>%s</code>'%s
# ops: ('app', i, text) append to span i (0-based; -1 last) ; ('add', text) new span at end ; ('ins', i, text) insert span before i ; ('rep', old, new) inside parts ; ('final', text)
OPS={
1:[('add','Undo safely and push to a private GitHub remote')],
2:[('rep','Unicode, part two: ','Unicode, part two (optional): '),('app',2,'; dividing money with '+C('BigDecimal'))],
5:[('app',1,'; '+C('NaN')+' and '+C('-0.0'))],
6:[('app',3,'; nested vs inner classes')],
7:[('app',0,'; value classes; '+C('Comparable')+' consistent with '+C('equals'))],
10:[('app',2,'; log or rethrow, never both')],
11:[('app',2,'; flaky tests and a fixed '+C('Clock'))],
12:[('app',0,'; attaching to a running JVM')],
14:[('app',0,'; checked exceptions in lambdas')],
16:[('app',0,', plus Θ and Ω')],
18:[('app',2,'; the n log n lower bound and counting sort')],
20:[('add','How balancing works: rotations, AVL and red-black invariants')],
21:[('app',1,'; cycle detection with three colours'),('app',3,'; sequenced collections')],
22:[('app',0,'; scheduling and context switches'),('app',2,'; the page cache'),('add','Containers are just processes: namespaces and cgroups')],
23:[('app',1,'; Native Image vs Leyden’s AOT cache')],
24:[('app',2,'; the JVM in a container')],
25:[('rep','<span>Reflection</span>','<span>Reflection, KSP and compiler plugins</span>'),('app',2,'; the configuration cache')],
54:[('add','Type checking, and how Kotlin’s K2 does it (optional)')],
26:[('app',2,', read-write locks')],
27:[('app',1,'; '+C('wait')+'/'+C('notifyAll'))],
28:[('add','Fork/Join, parallel streams and '+C('ScopedValue'))],
29:[('add','Bridging callbacks; channels')],
31:[('add','Beyond request/response: polling, SSE, WebSockets')],
32:[('app',2,'; REST vs gRPC vs GraphQL; webhooks')],
33:[('app',1,'; signing webhooks'),('app',3,', SSRF, unsafe deserialization')],
55:[('app',1,'; key rotation with JWKS'),('add','Passkeys and TOTP (optional)')],
34:[('app',2,'; views')],
35:[('app',0,'; crow’s-foot diagrams'),('app',2,'; keyset pagination')],
36:[('app',2,'; upserts and '+C('SKIP LOCKED'))],
56:[('add','Full-text search: an inverted index, then SQLite FTS5')],
37:[('app',1,'; seams in legacy code'),('add','Technical debt as a decision')],
38:[('app',1,'; ports and adapters')],
39:[('add','State machines, Command and Template Method')],
40:[('app',0,'; working with AI as a senior'),('rep','hotfixes, SemVer','hotfixes, a SemVer recap')],
43:[('app',1,'; load shedding')],
44:[('app',1,': Mermaid diagrams, Little’s law, SLOs'),('app',2,' and ADRs'),('final','design a pastebin: a one-page design doc and its ADRs (3–4 h, own sittings)')],
45:[('add','Evolving the API: tolerant readers, deprecation and sunset'),('final','Shelf v1 in Kotlin, with the lending slice ported to Java (8–12 h, own sittings)')],
46:[('app',0,'; load tests without coordinated omission'),('app',2,'; migrations; '+C('/live')+' and '+C('/ready')+' probes'),('final','Shelf v2: production-shaped, lending again in Java (6–10 h, own sittings)')],
47:[('ins',3,'From here to senior: pull requests, reviews, postmortems, estimates'),('final','port two Shelf endpoints to Spring Boot (2–4 h, own sitting)')],
50:[('ins',3,'Prefix sums, with Rabin–Karp (optional)')],
51:[('app',0,' (subset construction optional)'),('rep','Turing machines and','Turing machines (simulator optional) and')],
52:[('add','Calls, the stack and interrupts')],
53:[('app',1,'; inodes and links'),('app',2,'; fork/exec and PID 1; '+C('lsof')+', '+C('top')+', '+C('df')),('rep','SSH keys and','SSH keys (commit signing optional) and')],
57:[('ins',3,'Fencing tokens: leases that can’t corrupt storage'),('final','run the Raft simulator through a partition, write its safety argument, then break '+C('isUpToDate'))],
}
def fix(m):
    n=int(m.group(1)); li=m.group(0)
    if n not in OPS: return li
    pm=re.search(r'<div class="parts">(.*?)</div>',li,re.S)
    inner=pm.group(1)
    for op in OPS[n]:
        if op[0]=='rep':
            assert inner.count(op[1])==1,(n,op); inner=inner.replace(op[1],op[2])
    spans=re.findall(r'<span>(.*?)</span>(?!</span>)',inner)
    # robust split: top-level spans
    spans=[]; i=0
    while True:
        a=inner.find('<span>',i)
        if a<0: break
        depth=0; j=a
        while True:
            o=inner.find('<span',j+1); c=inner.find('</span>',j+1)
            if o!=-1 and o<c: depth+=1; j=o
            else:
                if depth==0: spans.append(inner[a+6:c]); i=c+7; break
                depth-=1; j=c
    tail=inner[i:]
    fin=None
    for op in OPS[n]:
        if op[0]=='app':
            k=op[1]; s=spans[k]
            # keep trailing tag (e.g. NEW tag) at end
            mm=re.search(r'( <span class="tag.*)$',s)
            spans[k]= (s[:mm.start()]+op[2]+mm.group(1)) if mm else s+op[2]
        elif op[0]=='add': spans.append(op[1])
        elif op[0]=='ins': spans.insert(op[1],op[2])
        elif op[0]=='final': fin=op[1]
    new='<div class="parts">'+''.join('<span>%s</span>'%s for s in spans)+tail+'</div>'
    li=li[:pm.start()]+new+li[pm.end():]
    if fin:
        fm=re.search(r'<div class="final">.*?</div>',li,re.S)
        fd='<div class="final"><b>FINAL</b> %s</div>'%fin
        if fm: li=li[:fm.start()]+fd+li[fm.end():]
        else:
            k=li.find(new)+len(new); li=li[:k]+'\n      '+fd+li[k:]
    return li
t2=re.sub(r'<li><span class="ln">L(\d+)</span>.*?</li>',fix,t,flags=re.S)
# stats
t2=t2.replace('<div><b>~195 h</b>core path<!--STATS--></div>','<div><b>~160 h</b>core lessons + ~41 h projects</div>\n  <div><b>7–12</b>months at 4–7 h a week</div>')
t2=t2.replace('<!--V7GAPS-->','').replace('<!--V7TRIMS-->','')
# E24 + electives intro
a='the full replication build: nextIndex, matchIndex, the commit rule, chaos tests</div>'
assert a in t2; t2=t2.replace(a,'the full replication build: nextIndex, matchIndex, the commit rule, chaos tests · longer: ~3 h incl. a 90-min final</div>')
a='Each takes 60–90 minutes,'
assert a in t2; t2=t2.replace(a,'Each takes 60–90 minutes (E24 about 3 h),')
open(p,'w').write(t2); print('roadmap ok')
