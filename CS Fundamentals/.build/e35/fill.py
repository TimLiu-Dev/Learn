"""Turns lesson.src.html into ../tpl/e35.html (E35).
<!--OUT:file--> becomes the escaped capture out/file; <!--OUT:file:a-b--> keeps lines a..b (1-based).
<!--CODE:...--> and <!--PRACTICE:...--> markers are left for build.py.
Rebuild: python3 fill.py && cd ../bin && python3 build.py ../tpl/e35.html ../../lessons/e35-programming-language-theory.html"""
import html, re, pathlib
here = pathlib.Path(__file__).parent

def out(m):
    name, rng = m.group(1), m.group(2)
    ls = here.joinpath("out", name).read_text().splitlines()
    if rng:
        a, b = map(int, rng.split("-")); ls = ls[a - 1:b]
    return html.escape("\n".join(ls), quote=False)

src = here.joinpath("lesson.src.html").read_text()
src = re.sub(r"<!--OUT:([\w.]+)(?::(\d+-\d+))?-->", out, src)
assert "<!--OUT:" not in src
here.joinpath("..", "tpl", "e35.html").write_text(src)
print("wrote ../tpl/e35.html")
