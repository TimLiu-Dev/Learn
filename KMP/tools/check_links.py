"""Checks every external link in the course. Run from the KMP folder: python3 tools/check_links.py"""
import re,glob,concurrent.futures as c,subprocess
u={}
for f in glob.glob('lessons/*.html')+glob.glob('reference/*.html')+glob.glob('*.md')+glob.glob('projects/*.md')+glob.glob('projects/*/*.md'):
    t=open(f).read()
    for x in re.findall(r'href="(https?://[^"]+)"',t)+re.findall(r'\]\((https?://[^)\s]+)\)',t): u.setdefault(x,f)
def chk(x):
    r=subprocess.run(['curl','-sL','-m','25','-A','Mozilla/5.0 (Macintosh) Chrome/140','-w','\n%{http_code} %{url_effective}',x],capture_output=True,errors='replace').stdout
    body,_,last=r.rpartition('\n'); code,_,eff=last.partition(' ')
    title=re.search(r'<title[^>]*>(.*?)</title>',body,re.S); frag=x.split('#')[1] if '#' in x else None
    return x,code,eff,(title[1].strip()[:70] if title else ''),(frag is None or frag in body)
with c.ThreadPoolExecutor(20) as p: rs=list(p.map(chk,u))
print(len(rs),'links')
for x,code,eff,t,fr in rs:
    if code!='200' or not fr or re.search('not found|404',t,re.I): print(code,x,'->',eff if eff!=x else '',t,'' if fr else 'NO FRAGMENT',u[x])

