"""Turns lesson.src.html into ../tpl/e40.html (E40).
<!--OUT:Name--> becomes the escaped capture out/Name.txt (made by ./capture.sh, which also checks
that the Kotlin and Java versions print the same). <!--CODE:...--> and <!--PRACTICE:...--> markers
are left for build.py.
Rebuild: ./capture.sh <names>; python3 fill.py; cd ../bin && python3 build.py ../tpl/e40.html ../../lessons/e40-computer-graphics.html
The PNGs the programs write (in .build/e40) are copied to lessons/img/e40/."""
import html
import shutil
import re
from pathlib import Path

here = Path(__file__).resolve().parent
src = (here / "lesson.src.html").read_text()
out = re.sub(r"<!--OUT:(\w+)-->", lambda m: html.escape((here / "out" / f"{m.group(1)}.txt").read_text().rstrip("\n"), quote=False), src)
assert "<!--OUT:" not in out
(here.parent / "tpl" / f"{here.name}.html").write_text(out)
print("wrote", here.parent / "tpl" / f"{here.name}.html")
img = here.parent.parent / "lessons" / "img" / here.name
img.mkdir(parents=True, exist_ok=True)
for p in sorted(here.glob("*.png")):
    shutil.copy(p, img / p.name)
    print("copied", p.name, p.stat().st_size, "bytes")
