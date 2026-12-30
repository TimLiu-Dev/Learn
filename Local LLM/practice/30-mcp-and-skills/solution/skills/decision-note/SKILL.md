---
name: decision-note
description: Writes a decision note for the notes-app team, in the team's Markdown format. Use when the user wants to record, document or write down a technical decision, a choice between options, or an ADR.
---

# Write a decision note

1. Collect three facts: the problem, the decision, and at least one disadvantage. If one is missing and the project does not show it, ask the user. Do not invent it.
2. Write one file `notes/NAME.md`. NAME uses small letters, digits and hyphens, for example `offline-first.md`.
3. Use exactly this format:

```
# Decision: one short sentence

Date: YYYY-MM-DD
Status: proposed

## Problem
One to three sentences.

## Decision
One to three sentences. Active verbs.

## Consequences
At least one disadvantage.
```

4. Status is `proposed`. Only a person changes it to `accepted`.
5. Run the check with the path of this skill folder, and repair the note until it prints OK:

```
python3 SKILL_FOLDER/scripts/check_note.py notes/NAME.md
```
