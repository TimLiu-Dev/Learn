# PR1 — project review M1–M4 (2026-12-18)
- M1: added JDK 25 toolchain one-time download note (page setup + README). Fresh copy: starter_kotlin stage 1 1/10 with TODO hint; solution_java 49/49; ascii_case_regex bug fails stage 5.
- M2: L40 forward ref → "as you did in M1 (L40 later)". Fresh copy: starter_kotlin 2/13 stage 1; solution_java 68/68; trie_skips_exact_word fails stage 4. README OK.
- M3: same L40 fix in .build/m3/page.src.html, rebuilt via fill_page.py (output identical otherwise). README: git init -b main, mkdir ~/katas. Fresh copy: no-baseline FAIL with freeze instructions; starter + baseline stages 1–2 pass; solution_java 13/13 (87.5x, 64 MB ok); percentile_off_by_one fails stage 1.
- M4: setup used "course/..." placeholder → $M4 var; L12,L40 / L37,L40 / "L40 way" forward refs → M1–M3; L32 monotonic-clock forward ref → L16 nanoTime. README: launcher path app/build/..., $M4. Fresh copy: starter_kotlin 3/9 stage 1; solution_java 29/29 (~11 s); timeout_not_cancelled fails stage 3.
- pg_check 0 problems (no practices); cdp 420px: no horizontal scroll, nav correct on all four.
