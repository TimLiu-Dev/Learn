# M5 · Chat Server

The full page, with the spec, milestones and hints: ../m5-chat-server.html

## Setup

    mkdir -p ~/katas && cp -R starter_kotlin ~/katas/m5      # or starter_java
    cd ~/katas/m5 && git init -b main && git add . && git commit -m "M5 starter"
    git switch -c chat
    ./gradlew installDist
    build/install/chat/bin/chat --tcp-port 7070 --http-port 8088 --users users.txt

Demo accounts (users.plain.txt): alice/wonderland, bob/builder, carol/singing.

## Trying it by hand

    curl -s -X POST localhost:8088/login -d '{"user":"alice","password":"wonderland"}'
    java "$COURSE/projects/m5/tools/ChatClient.java" 7070       # type AUTH <token>, JOIN lobby, ...
    curl -N -H "Authorization: Bearer <token>" localhost:8088/rooms/lobby/events

ChatClient sends each typed line as one length-prefixed frame and prints each frame it receives.

## The checker

From ~/katas/m5, with COURSE set to the course folder:

    ./gradlew installDist && java "$COURSE/projects/m5/check/Check.java" build/install/chat/bin/chat --stage 1

--stage N runs stages 1..N and stops after the first stage with a FAIL.
Stages: 1 HTTP login and TCP AUTH · 2 rooms and broadcast order · 3 50 clients ·
4 a slow client · 5 fragments, malformed input, limits, idle timeout · 6 SSE · 7 SIGTERM.
A full run takes about 20 seconds. The checker runs your server with --max-queue 2048.

## The command

    chat --tcp-port P --http-port Q --users FILE [--token-ttl SECONDS] [--idle-timeout SECONDS] [--max-queue N]

Port 0 means any free port. Defaults: token-ttl 3600, idle-timeout 300, max-queue 1024.
Prints "ready tcp=<port> http=<port>" once both ports listen. Bad options or an unreadable
users file: "error: ..." on stderr, exit 2. SIGTERM: graceful shutdown, exit 143.

## Making a users file

    java "$COURSE/projects/m5/tools/HashPasswords.java" < users.plain.txt > users.txt   # from ~/katas/m5

## What's here

    starter_kotlin/, starter_java/    Gradle 9.7.1 projects to copy (JDK 25 toolchain)
    check/Check.java                  the checker (JDK only, one file)
    data/                             demo users (plain and hashed)
    tools/                            HashPasswords.java, ChatClient.java, try_bug.sh, verify.sh
    solution_kotlin/, solution_java/  reference solutions: open them only after the checker is green
    bugs/                             seeded bugs the checker must catch (BUG.txt + patch.diff + changed files)
