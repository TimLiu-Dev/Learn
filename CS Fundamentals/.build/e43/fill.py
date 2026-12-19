"""Turns lesson.src.html into ../tpl/e43.html (E43).
<!--OUT:Name--> becomes the escaped capture out/Name.txt (made by ./capture.sh, which also checks
that the Kotlin and Java versions print the same). <!--CODE:...--> and <!--PRACTICE:...--> markers
are left for build.py.
Rebuild: ./capture.sh Autograd Optim Init Conv AttnGrad TinyGpt; python3 fill.py; cd ../bin && python3 build.py ../tpl/e43.html ../../lessons/e43-deep-learning-ii.html"""
import html
import re
from pathlib import Path

here = Path(__file__).resolve().parent
src = (here / "lesson.src.html").read_text()
out = re.sub(r"<!--OUT:(\w+)-->", lambda m: html.escape((here / "out" / f"{m.group(1)}.txt").read_text().rstrip("\n"), quote=False), src)
assert "<!--OUT:" not in out
(here.parent / "tpl" / f"{here.name}.html").write_text(out)
print("wrote", here.parent / "tpl" / f"{here.name}.html")
