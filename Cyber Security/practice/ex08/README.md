# ex08: one policy (Lesson 8)

`ex08/starter/src/main/kotlin/ex08/GroupService.kt` belongs to SplitSafe for companies. Every function checks something, and each one something else. Run the commands in the `practice` folder.

## The rules

| | Owner | Member | Colleague, not in the group | Admin | Support |
|---|---|---|---|---|---|
| Read group and receipts, find in search | yes | yes | no | yes | yes |
| Rename or delete group | yes | no | no | yes | no |
| Edit a receipt: `shop` and `cents` only | only the author, and only before the approval | same | no | same | no |
| Approve a receipt | no | no | no | yes, but not their own | no |
| Export the company's receipts | no | no | no | yes | no |

Nobody, in any role, reaches another company. If the caller may not see an object, throw `NotFound`. If they may see it but not do this, throw `Forbidden`.

## Steps

1. **Review.** For each of the eight functions, write down what is missing, with the name: BFLA, BOLA, BOPLA or tenant. At least seven functions have a problem.
2. **Run the table:** `./gradlew :ex08:starter:test`
3. **Write one policy** in a new file `Policy.kt`, with `can(caller, action, group)`. Then make every function ask it.
4. **Compare** with `ex08/solution/`.

**Think further:** support staff can read everything in the company. Is that a good rule? How would you design it so that they can help, and users can still trust the product? (Ideas: with the user's consent, for one hour, with a log entry that the user can see.)

**Portfolio:** `findings/ex08.md` with the table of step 1.
