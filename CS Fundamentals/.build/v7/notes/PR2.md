# PR2 — project review M5, M6, M7 (2026-12-18)

## M5 Chat Server
- FLAKE FIXED: stage 3 bursts ~1,272 frames per member but default --max-queue is 1024; on a loaded machine (load ~4.7) one run evicted u38 with slow_consumer (solution, stage 3 FAIL). Checker's main server now runs with --max-queue 2048 (comment in Check.java; stage-4 hint updated). Re-verified: solution_kotlin + solution_java 105/105; unbounded_queue + global_lock_broadcast still FAIL stage 4.
- Page: tools/HashPasswords.java and tools/ChatClient.java commands pointed at ~/katas/m5/tools (not in starter) -> now "course/projects/m5/tools/..."; setup note says checker uses --max-queue 2048. README same fixes.
- Fresh copy: starter_java stage 1 FAIL with milestone-1 hint, no checker stack trace; solution_kotlin 105 PASS (19/26/4/5/27/15/9).
## M6 Ledger
- L59 pointer reframed as optional later reading. README git steps aligned with page (commit, branch "ledger").
- Fresh copy: starter_java stage 1 FAIL (TODO M1 + hint); solution_kotlin 97 PASS (26 at stage 1 as page says). deferred_tx_upgrade bug FAILs stage 3 with SQLITE_BUSY hint.
- Open: DEFERRED/IMMEDIATE probe numbers (0 vs 2,755/3,200) not re-run.
## M7 Legacy Rescue
- Stretch goal forward ref (L45) -> L50 stress tester / L54 property tests. README: added mkdir, split `test installDist` (failing test stopped installDist).
- Fresh copy: starter_java stage 1 4 PASS, 2 FAIL (Run date clock leak hint); solution_kotlin ALL PASS. overdue_ties_reversed FAILs stage 2.
## All three pages
- Added toolchain note: first build downloads JDK 25 once if not in ~/.gradle/jdks; checker runs on JDK 26.
- Browser: no errors, scrollWidth == clientWidth at narrow width. qa.py --strict exit 0.
