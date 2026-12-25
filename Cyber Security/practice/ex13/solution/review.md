# Review: "Invitations by email and PDF export"

| File | Line | CWE | What can an attacker do? | Fix | Blocks? |
|---|---|---|---|---|---|
| InviteService.kt | 20 | 338 | Try codes until a foreign group opens | 16 bytes from `SecureRandom`, as hex | yes |
| InviteService.kt | 22 | 532 | Join groups with codes from the log | Log the ID of the invite, not the code | no, but soon |
| InviteService.kt | 28 | 613 | Use a code from an old email years later | Save `createdAt`, refuse after `validDays` | yes |
| GroupController.kt | 30 | 307 | Try all 1,000,000 codes within hours | Bring back `limiter.check("join", caller.id, perMinute = 5)` | yes |
| ExportController.kt | 17 | 639 | Export the receipts of any group | `groups.requireMember(caller, id)` as first line | yes |
| ExportController.kt | 24 | 639 | Load exports of other groups by guessing names | Save exports with group ID in the database, check membership at download | yes |
| ExportController.kt | 26 | 22 | Read other PDF files of the server | Download by export ID. The name never comes from the client | yes |
| ReceiptRepository.kt | 11 | 89 | Read other tables, letter by letter, through the order of the result | Bring back the map of allowed columns | yes |
| PaymentWebhook.java | 36 | 636 | Report payments as done that never happened | Missing header or exception means 401 | yes |
| InviteMail.java | 19 | 79 | Send phishing text from SplitSafe's own address | Escape both values with `HtmlUtils.htmlEscape`, limit their length | yes |
| application.yml | 8 | 200 | Download a heap dump with keys and tokens | `include: health` | yes |

One more thought, which the script does not count: `accept` first reads the invite and marks it later. Two requests at the same moment can both use one code (Lesson 12, CWE-362).

## Summary for the author

This cannot be merged yet. The most urgent points are the webhook, which accepts messages without a signature, and the two export functions, which work for groups of other users. Problems 1, 3 and 4 belong together: a short, predictable code without expiry and without a limit opens every group. The invitation flow itself is clear and has a test, and hiding the code from the API's reply is a good decision.
