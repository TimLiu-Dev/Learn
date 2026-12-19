# usage: python3 drift.py : rebuild every templated lesson (core 00NN and electives eKK) into a temp dir with build.py
# and diff against the built page in lessons/. Reports SAME / DIFF (n lines). Pipelines that post-process the built
# page (fill/inject after build) show as DIFF and need their own recipe; this flags stale pages, it never writes lessons/.
import glob, os, subprocess, tempfile, difflib
W = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
tmp = tempfile.mkdtemp()
for tpl in sorted(glob.glob(f'{W}/.build/tpl/*.html')):
    key = os.path.basename(tpl)[:-5]                     # 0016 or e01
    built = glob.glob(f'{W}/lessons/{key}-*.html')
    if not built:
        print(f'{key}: no built page'); continue
    out = os.path.join(tmp, os.path.basename(built[0]))
    r = subprocess.run(['python3', 'build.py', tpl, out], cwd=os.path.dirname(__file__), capture_output=True, text=True)
    if r.returncode:
        print(f'{key}: BUILD FAILED {r.stderr.strip()[-200:]}'); continue
    a, b = open(built[0]).read().splitlines(), open(out).read().splitlines()
    d = [l for l in difflib.unified_diff(a, b, lineterm='', n=0) if l[:1] in '+-' and l[:3] not in ('+++', '---')]
    print(f'{key}: SAME' if not d else f'{key}: DIFF ({len(d)} lines) first: {d[0][:120]}')
