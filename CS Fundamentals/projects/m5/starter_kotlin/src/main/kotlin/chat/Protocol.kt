package chat

/**
 * The protocol grammar as a pure function: one frame's text in, a command (or the error to send) out.
 * No sockets here, so it's quick to unit-test. Shape the types as you like; this is one start.
 */
sealed interface Command {
    data class Join(val room: String) : Command
    // AUTH, LEAVE, MSG, WHO, QUIT …
}

fun parseCommand(line: String): Command = TODO("Milestone 2: parse '$line' following the spec's grammar")
