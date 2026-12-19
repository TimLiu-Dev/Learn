M6 · The Ledger That Never Loses a Cent
=======================================

A JSON HTTP API that moves money between accounts in SQLite. It has to stay correct under 16
concurrent clients, retries with the same Idempotency-Key, and a kill -9 in the middle of the load.
The full spec, milestones and hints are on the project page: projects/m6-ledger.html.

Setup
-----
    mkdir -p ~/katas && cp -R starter_java ~/katas/m6      # or starter_kotlin
    cd ~/katas/m6 && git init -b main && git add . && git commit -m "M6 starter"
    git switch -c ledger
    ./gradlew installDist                                  # builds app/build/install/ledger/bin/ledger
    ./gradlew test                                         # 1 of the 3 example tests fails until M1

Run it by hand
--------------
    app/build/install/ledger/bin/ledger --port 8080 --db ledger.db
    curl -s -X POST localhost:8080/accounts -d '{"owner":"Ada","currency":"EUR","openingBalance":10000}'

Check it (from ~/katas/m6; point at the course's projects/m6/check/Check.java)
-------------------------------------------------------------------------------
    java <course>/projects/m6/check/Check.java app/build/install/ledger/bin/ledger --stage 1
    java <course>/projects/m6/check/Check.java app/build/install/ledger/bin/ledger      # all 7 stages

Stages: 1 accounts and validation · 2 single transfers · 3 idempotency keys · 4 concurrency hammer ·
5 keyset pagination · 6 crash with kill -9 · 7 migrations. --stage N runs 1..N and stops at the first
failing stage. Each FAIL shows the request, what was expected, what came back and a hint. The server's
output is kept in the temp folder named at the end.

What's here
-----------
    migrations/          001_init.sql, 002_add_transfer_memo.sql (also inside each starter)
    starter_java/        Gradle project: argument parsing, the migration convention, 3 example tests
    starter_kotlin/      the same in Kotlin
    check/Check.java     the black-box checker (JDK only)
    solution_java/       reference solutions: open them only after the checker is green
    solution_kotlin/
    bugs/                six seeded mistakes, each a BUG.txt + patch.diff + changed file
    tools/verify.sh      builds everything and runs the checker against solutions, bugs and starters
