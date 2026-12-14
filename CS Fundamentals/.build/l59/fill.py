"""Turns lesson.src.html into ../tpl/0059.html (L59).
<!--OUT:file--> becomes the escaped capture out/file (minus a leading "===== file" header line);
<!--OUT:file:a-b--> keeps only lines a..b (1-based, after the header).
<!--CODE:...--> and <!--PRACTICE:...--> markers are left for build.py.
Rebuild: python3 fill.py && cd ../bin && python3 build.py ../tpl/0059.html ../../lessons/0059-shipping-safely.html"""
import html, re, pathlib
here = pathlib.Path(__file__).parent

def out(m):
    name, rng = m.group(1), m.group(2)
    ls = here.joinpath("out", name).read_text().rstrip("\n").splitlines()
    if ls and ls[0].startswith("====="): ls = ls[1:]
    if rng:
        a, b = map(int, rng.split("-")); ls = ls[a - 1:b]
    return html.escape("\n".join(ls), quote=False)

src = here.joinpath("lesson.src.html").read_text()
src = re.sub(r"<!--OUT:([\w.]+)(?::(\d+-\d+))?-->", out, src)
assert "<!--OUT:" not in src
here.joinpath("..", "tpl", "0059.html").write_text(src)
print("wrote ../tpl/0059.html")
