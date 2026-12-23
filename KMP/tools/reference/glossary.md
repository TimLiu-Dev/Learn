title: Glossary
---
| Word | Meaning in this course |
|---|---|
| **ABI** | the public shape of compiled code. If it changes, programs that were already compiled may break |
| **actual / expect** | `expect` declares something in common code; each target supplies one `actual` |
| **ADR** | architecture decision record: one page that saves the reason for a decision |
| **AGP** | Android Gradle Plugin |
| **backoff** | waiting longer after each failed try |
| **base** | in a merge, the last version both sides had in common |
| **common code** | code in `commonMain`, compiled for every target |
| **conflate** | keep only the newest value if the reader is slow |
| **convention plugin** | your own Gradle plugin with settings that all modules share |
| **cursor** | a token from the server that says where to continue reading |
| **dirty** | changed on the phone and not yet known to the server |
| **drill** | a small coding exercise with tests, in `projects/0-drills` |
| **dSYM** | the file that turns addresses in an iOS crash into names and lines |
| **DTO** | data transfer object: a class that copies the server's JSON |
| **engine** | the part of Ktor that opens the connections |
| **fake** | a small working stand-in used in tests |
| **framework** | the form in which Xcode uses compiled Kotlin |
| **heartbeat** | a message that only says "I am still here" |
| **idempotent** | safe to do twice: the second time changes nothing |
| **klib** | a compiled Kotlin library for native targets |
| **KSP** | Kotlin Symbol Processing: generates code, for example for Room |
| **mapping file** | the file that turns names shortened by R8 back into yours |
| **optimistic update** | show the result before the server confirms, and undo it if the server refuses |
| **Skia** | the engine that draws Compose on iOS |
| **SKIE** | a compiler plugin that makes Kotlin's API nicer in Swift |
| **shadow run** | run new code next to old code and compare, while users get the old result |
| **source set** | a folder of code that is compiled for certain targets |
| **target** | a platform you compile for, such as `iosArm64` |
| **three-way merge** | combine two versions by comparing both with the base |
| **umbrella** | the module that gathers all shared code into one iOS framework |
| **version catalog** | `libs.versions.toml`, the one list of versions |
