# ex09: three interpreters (Lesson 9)

`ex09/starter/src/main/kotlin/ex09/ReceiptArchive.kt` talks to a database, to the file system and to a shell. A former colleague "secured" it with filters. Run the commands in the `practice` folder.

1. **Attack on paper.** For each of the three functions, write down one input that gets past the filter, before you look at the judge.
2. **Run the attacks:** `./gradlew :ex09:starter:test`. They are real: the judge creates a file named `pwned` through your code, in a temporary folder.
3. **Repair** all three functions. Delete the filter completely.
4. **Compare** with `ex09/solution/`.

**Questions for your notes**

- One attack only changes the *order* of the results. How does an attacker read a password hash with it, letter by letter?
- `readScan` checks the path, but what if a file in the folder is a symbolic link to `/etc/passwd`? Who could create such a link, and when does that matter?
- `sizeOfScan` starts a program to learn the size of a file. What would you write in a code review?

**Portfolio:** `findings/ex09.md`, one finding for the shell command. Class: [CWE-78](https://cwe.mitre.org/data/definitions/78.html), [ASVS 1.2.5](https://github.com/OWASP/ASVS/blob/v5.0.0/5.0/en/0x10-V1-Encoding-and-Sanitization.md). Severity: think about what the user account of the server may do.
