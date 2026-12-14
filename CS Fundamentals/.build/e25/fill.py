"""Turns lesson.src.html into ../tpl/e25.html (E25).
<!--OUT:file--> becomes the escaped capture out/file (minus a leading "===== file" header line from run.sh).
<!--CODE:...--> markers are left for build.py.
Rebuild: python3 fill.py && cd ../bin && python3 build.py ../tpl/e25.html ../../lessons/e25-crdts-and-offline-first.html"""
import html, re, pathlib
here = pathlib.Path(__file__).parent

def out(m):
    ls = here.joinpath("out", m.group(1)).read_text().splitlines()
    if ls and ls[0].startswith("====="): ls = ls[1:]
    return html.escape("\n".join(l.rstrip() for l in ls), quote=False)

src = here.joinpath("lesson.src.html").read_text()
src = re.sub(r"<!--OUT:([\w.]+)-->", out, src)
assert "<!--OUT:" not in src
here.joinpath("..", "tpl", "e25.html").write_text(src)
print("wrote ../tpl/e25.html")
