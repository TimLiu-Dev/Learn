# Pastes captured outputs into the built E22 lesson.
#   <!--OUT:Name[@a-b]--> -> escaped out/Name.txt (optional 1-based inclusive line range)
#   Lines starting with "$ " become styled shell prompts.
# Rebuild order (from .build/): e22/capture.sh (optional, re-runs everything; run it from .build/e22),
#   cd bin && python3 build.py ../tpl/e22.html ../../lessons/e22-search-engines.html, then python3 ../e22/fill.py
import html, re
from pathlib import Path

here = Path(__file__).resolve().parent
lesson = here.parent.parent / "lessons" / "e22-search-engines.html"
s = lesson.read_text()

def out(m):
    lines = (here / "out" / (m.group(1) + ".txt")).read_text().rstrip("\n").split("\n")
    if m.group(2):
        a, b = map(int, m.group(2).split("-"))
        lines = lines[a - 1:b]
    return "\n".join('<span class="p">$ </span>' + html.escape(l[2:], quote=False) if l.startswith("$ ")
                     else html.escape(l, quote=False) for l in lines)

s, n = re.subn(r"<!--OUT:([\w.]+)(?:@(\d+-\d+))?-->", out, s)
lesson.write_text(s)
print(f"{n} outputs pasted")
