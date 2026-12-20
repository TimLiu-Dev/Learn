"""Every lab starter must FAIL its tests (else the lab teaches nothing). Usage: python3 scripts/check_starters.py | grep -v "^ok"""
import glob, os, re, subprocess, sys, tempfile
JAVAC="/opt/homebrew/opt/openjdk@25/bin/javac"; JAVA="/opt/homebrew/opt/openjdk@25/bin/java"
for p in sorted(glob.glob(os.path.join((sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.dirname(os.path.abspath(__file__)))),"lessons","*.html"))):
    h=open(p,encoding="utf-8").read()
    s=re.search(r'<script type="text/plain" class="starter-code">\s*(.*?)\s*</script>',h,re.S)
    t=re.search(r'<script type="text/plain" class="test-harness">\s*(.*?)\s*</script>',h,re.S)
    if not s or not t: print("NO-LAB",os.path.basename(p)); continue
    with tempfile.TemporaryDirectory() as d:
        open(f"{d}/Solution.java","w").write(s.group(1))
        open(f"{d}/Lab.java","w").write(t.group(1).replace("// __STUDENT_CODE__",""))
        c=subprocess.run([JAVAC,f"{d}/Solution.java",f"{d}/Lab.java"],capture_output=True,text=True)
        if c.returncode: print("STARTER-NOCOMPILE",os.path.basename(p),c.stderr[:200]); continue
        r=subprocess.run([JAVA,"-cp",d,"Lab"],capture_output=True,text=True,timeout=10)
        m=re.search(r"SUMMARY:(\d+)/(\d+)",r.stdout)
        tot=re.findall(r"Passed (\d+) of (\d+)",r.stdout)
        print(("STARTER-PASSES!! " if (m and m.group(1)==m.group(2)) or (tot and tot[-1][0]==tot[-1][1]) else "ok "),os.path.basename(p),(m.group(0) if m else tot[-1] if tot else r.stdout.strip()[-60:]))
