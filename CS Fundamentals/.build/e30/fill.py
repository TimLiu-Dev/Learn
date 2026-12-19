# Run after build.py: pastes C/Rust sources and captured outputs into the built E30 lesson.
#   <!--RAW:e30/path-->           the whole file, HTML-escaped
#   <!--RAW:e30/path@A-B-->       only lines A..B (1-based, inclusive)
# Rebuild: bash .build/e30/capture.sh   (only to re-capture outputs; addresses change)
#          cd .build/bin && python3 build.py ../tpl/e30.html ../../lessons/e30-c-and-manual-memory.html
#          python3 ../e30/fill.py
import html, pathlib, re
B = pathlib.Path(__file__).resolve().parent.parent          # .build/
lesson = B.parent / "lessons" / "e30-c-and-manual-memory.html"

def raw(m):
    lines = (B / m.group(1)).read_text().rstrip("\n").split("\n")
    if m.group(2):
        lines = lines[int(m.group(2)) - 1:int(m.group(3))]
    return html.escape("\n".join(lines), quote=False)

s = lesson.read_text()
s = re.sub(r"<!--RAW:([\w/.]+)(?:@(\d+)-(\d+))?-->", raw, s)
assert "<!--RAW:" not in s and "<!--CODE:" not in s
lesson.write_text(s)
print("filled", lesson.name)
