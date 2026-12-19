"""Rebuild E41: python3 fill.py, then build.py.

Reads .build/e41/lesson.src.html, replaces each <!--OUT:name--> with the HTML-escaped,
captured output in .build/e41/out/name, and writes .build/tpl/e41.html.
Then: cd .build/bin && python3 build.py ../tpl/e41.html ../../lessons/e41-cryptography-theory.html
"""
import html, pathlib, re

here = pathlib.Path(__file__).resolve().parent
src = (here / "lesson.src.html").read_text()
out = re.sub(r"<!--OUT:([\w.]+)-->",
             lambda m: html.escape((here / "out" / m.group(1)).read_text().rstrip("\n"), quote=False), src)
(here.parent / "tpl" / "e41.html").write_text(out)
print("wrote tpl/e41.html")
