package chat

import kotlin.system.exitProcess

// M5 · Chat Server. The page has the spec; check/Check.java is the judge.
//   ./gradlew installDist
//   build/install/chat/bin/chat --tcp-port 7000 --http-port 8080 --users users.txt
//   java ../check/Check.java build/install/chat/bin/chat --stage 1
//
// Suggested files as you go (one idea each): Users.kt, Tokens.kt, HttpApi.kt, Frames.kt,
// Protocol.kt, Outbox.kt, Hub.kt (rooms), Connection.kt (one TCP client), ChatServer.kt.

fun main(args: Array<String>) {
    val options = try {
        parseOptions(args)                      // provided: the command line is not the interesting part
    } catch (e: UsageError) {
        System.err.println("error: ${e.message}")
        System.err.println(USAGE)
        exitProcess(2)
    }
    TODO(
        "Milestone 1: load ${options.usersFile} (exit 2 with 'error: …' if you can't), start the HTTP server " +
            "with POST /login, bind the TCP listener, register a shutdown hook, then print " +
            "'ready tcp=<port> http=<port>' with the real ports"
    )
}
