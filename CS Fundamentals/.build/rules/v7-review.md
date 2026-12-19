# v7 check #2: independent review (economical)

Read `.build/rules/v6-review.md` first. Its per-lesson procedure applies, with these v7 differences.

- **Scope.** Your prompt names the pages. Each was changed by a v7 builder, whose summary is in `.build/v7/integration.md`. The plan is in `.build/v7/plan.md`.
- **Focus.** Concentrate on what v7 added or changed:
  - new sections, parts, practices and quizzes;
  - trims, and dangling references left by trims;
  - times;
  - the honest labels on long finals.

  Skim the unchanged v6 content; it was already reviewed.
- **No before/after diff.** For pages marked "no diff", the builder lost its backup, so you can't compare versions. Read the v7-touched parts line by line instead: look for broken markup, duplicated or half-applied edits, and part numbering or toc mismatches.
- **Credits are limited.**
  - Read pages through a text-stripping script, not raw HTML. Don't re-read whole files.
  - Re-run code only when you doubt an output.
  - Check facts only when a claim looks wrong or is version-sensitive.
- **Fix definite problems** in the true source, then rebuild with the recipe given in integration.md or NOTES.md.
  - Keep the voice. Don't restructure.
  - Don't edit shared files (assets, `.build/bin`, `reference/*`); list what they need instead.
- **Finish.** For every page you touched:
  - `pg_check` → `0 problem(s)`;
  - `qa.py --strict` → OK;
  - one browser check.

## Report

Per page, under 150 words:

- what you fixed, and why;
- what you judged fine;
- what is still open;
- the check lines.

Write progress to `.build/v7/notes/<your-id>.md`. Don't spawn subagents.
