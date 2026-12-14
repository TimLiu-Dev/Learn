package libsys

import java.io.File
import java.io.IOException
import java.io.PrintStream
import java.io.UncheckedIOException
import java.nio.file.Path
import java.time.Clock
import java.time.ZoneOffset
import kotlin.system.exitProcess
import libsys.adapters.CommandLine
import libsys.adapters.FileEventSource
import libsys.application.BatchService

/** Composition root: the only place that knows about files, System.out and the real clock. */
fun main(args: Array<String>) {
    val start = System.nanoTime()
    val code = run(args, System.out)
    System.err.println("elapsed ${(System.nanoTime() - start) / 1_000_000} ms")
    exitProcess(code)
}

fun run(args: Array<String>, stdout: PrintStream): Int {
    val cli = try {
        CommandLine.parse(args)
    } catch (e: CommandLine.Invalid) {
        stdout.println(e.message)
        return 2
    }
    val clock = cli.today
        ?.let { Clock.fixed(it.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC) }
        ?: Clock.systemDefaultZone()
    val source = try {
        FileEventSource.open(Path.of(cli.file))
    } catch (e: IOException) {
        stdout.println("error: cannot read ${cli.file}")
        return 1
    }
    return try {
        BatchService(stdout::println, clock).run(source, File(cli.file).name)
    } catch (e: UncheckedIOException) {
        stdout.println("error: ${e.message}")
        1
    }
}
