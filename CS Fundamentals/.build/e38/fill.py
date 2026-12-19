# Run after build.py: pastes captured outputs into the built E38 lesson.
#   <!--RAW:e38/path-->           the whole file, HTML-escaped
#   <!--RAW:e38/path@A-B-->       only lines A..B (1-based, inclusive)
# Rebuild: bash .build/e38/capture.sh   (only to re-capture outputs; timings change)
#          cd .build/bin && python3 build.py ../tpl/e38.html ../../lessons/e38-computer-architecture-ii.html
#          python3 ../e38/fill.py
import html, pathlib, re
B = pathlib.Path(__file__).resolve().parent.parent          # .build/
lesson = B.parent / "lessons" / "e38-computer-architecture-ii.html"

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
