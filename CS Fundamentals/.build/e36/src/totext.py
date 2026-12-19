"""usage: python3 -I totext.py in.html out.txt : crude HTML to text for grepping fetched sources."""
import re, html, sys
s = open(sys.argv[1], encoding="utf-8", errors="replace").read()
t = re.sub(r"<script.*?</script>|<style.*?</style>", "", s, flags=re.S)
t = html.unescape(re.sub(r"<[^>]+>", " ", t))
t = re.sub(r"[ \t]+", " ", t)
t = re.sub(r"\n\s*\n+", "\n", t)
open(sys.argv[2], "w").write(t)
