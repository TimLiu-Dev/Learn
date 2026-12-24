title: Data, network and sync
---
## Where does it go?

| Data | Place |
|---|---|
| settings, small lists | DataStore, one instance per file |
| anything you search or sort | Room |
| tokens | Keystore with an encrypted file, or Keychain |
| photos | files, with the path in Room |

## Every request ends in one of these

| Result | Meaning | React |
|---|---|---|
| 2xx | done | use it |
| 401 | login not valid | refresh once, then sign out |
| 409 | somebody was faster | merge, then send again |
| 429 | too many requests | wait for `Retry-After`, then try again |
| other 4xx | the request is wrong | do not repeat, show or log it |
| 5xx, timeout, no connection | unknown | try again later, waiting longer each time |

Repeat a write only if it carries an id made on the phone.

## Sync in ten lines

1. The screen reads only from the database.
2. An edit changes the row and sets `dirty`. Store each change in `sentJson` before sending it; no answer means send the same again.
3. Push: send the fields and the `version` they are based on.
4. Accepted: store the new version. Clear `dirty` only if the note still says what you sent.
5. Conflict: merge base, local and remote, field by field. Then push again.
6. If both changed the same text, the server's wins and yours is kept to show.
7. A delete is a mark until the server confirms it.
8. An edit beats a delete.
9. Pull page by page. Save each page and its cursor in one transaction.
10. A pull never overwrites a dirty row.

## Room

- KSP for **every** target.
- `@ConstructedBy` for iOS.
- `@Upsert`, not `REPLACE`.
- Commit the schema files. Never edit a migration that has shipped.
- Test migrations with a real old file that has rows in it.
