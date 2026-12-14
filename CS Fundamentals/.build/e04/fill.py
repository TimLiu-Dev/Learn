# Pastes captured outputs into the built elective: <!--OUT:Name.kt--> -> escaped outs/Name.kt.txt
# Rebuild order (from .build/): e04/capture.sh and e04/final/capture.sh (optional, re-run everything; run from e04),
#   python3 bin/build.py tpl/e04.html ../lessons/e04-range-and-spatial.html, python3 e04/fill.py
import html, re
from pathlib import Path

here = Path(__file__).resolve().parent
lesson = here.parent.parent / "lessons" / "e04-range-and-spatial.html"
s = lesson.read_text()

def out(m):
    text = (here / "outs" / (m.group(1) + ".txt")).read_text().rstrip("\n")
    return html.escape(text, quote=False)

s, n = re.subn(r"<!--OUT:([\w.]+)-->", out, s)
lesson.write_text(s)
print(f"{n} outputs pasted")
