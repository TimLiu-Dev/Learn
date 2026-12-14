# Pastes captured outputs into the built elective: <!--OUT:Name.kt--> -> escaped outs/Name.kt.txt
# Rebuild order (from .build/): e02/capture.sh and e02/final/capture.sh (optional, re-run everything; run from e02),
#   python3 bin/build.py tpl/e02.html ../lessons/e02-string-algorithms.html, python3 e02/fill.py
import html, re
from pathlib import Path

here = Path(__file__).resolve().parent
lesson = here.parent.parent / "lessons" / "e02-string-algorithms.html"
s = lesson.read_text()

def out(m):
    text = (here / "outs" / (m.group(1) + ".txt")).read_text().rstrip("\n")
    return html.escape(text, quote=False)

s, n = re.subn(r"<!--OUT:([\w.]+)-->", out, s)
lesson.write_text(s)
print(f"{n} outputs pasted")
