"""Builds projects/m3-performance-clinic.html from page.src.html and the real captures.

    python3 .build/m3/fill_page.py

Captures (plain text, HTML-escaped here) live in .build/m3/captures/:
  small_head.txt, small_rest.txt   patient report on data/small.log
  starter_nobase.txt               checker vs starter, no --baseline, --stage 1
  base_times.txt                   /usr/bin/time -p loop on the frozen patient
  hot0.txt                         jfr view hot-methods of the patient (top lines)
  histo.txt                        jcmd GC.class_histogram of the patient mid-run
"""
import html, pathlib
B = pathlib.Path(__file__).resolve().parent
W = B.parents[1]
src = (B / 'page.src.html').read_text()
for key, name in [('SMALL_HEAD', 'small_head'), ('SMALL_REST', 'small_rest'), ('STARTER_NOBASE', 'starter_nobase'),
                  ('BASE_TIMES', 'base_times'), ('HOT0', 'hot0'), ('HISTO', 'histo')]:
    text = (B / 'captures' / (name + '.txt')).read_text().rstrip('\n')
    src = src.replace('@@CAP_%s@@' % key, html.escape(text, quote=False))
assert '@@CAP_' not in src
(W / 'projects' / 'm3-performance-clinic.html').write_text(src)
print('wrote', W / 'projects' / 'm3-performance-clinic.html')
