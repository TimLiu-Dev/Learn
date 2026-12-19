import java.io.File
import java.io.IOException
import java.lang.ProcessBuilder.Redirect

// msh on the JVM: same parsing rules, ProcessBuilder instead of fork/exec/pipe/dup2.
data class Stage(val argv: MutableList<String> = mutableListOf(), var input: String? = null, var output: String? = null)

class SyntaxError : Exception()

fun parse(line: String): Pair<List<Stage>, Boolean> {         // stages, and whether it ends in &
    val stages = mutableListOf(Stage())
    val words = line.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.iterator()
    var background = false
    while (words.hasNext()) {
        when (val w = words.next()) {
            "&" -> { background = true; break }
            "|" -> { if (stages.last().argv.isEmpty()) throw SyntaxError(); stages += Stage() }
            "<", ">" -> {
                if (!words.hasNext()) throw SyntaxError()
                if (w == "<") stages.last().input = words.next() else stages.last().output = words.next()
            }
            else -> stages.last().argv += w
        }
    }
    if (stages.last().argv.isEmpty() && stages.size > 1) throw SyntaxError()
    return stages.filter { it.argv.isNotEmpty() } to background
}

fun main() {
    var cwd = File(System.getProperty("user.dir"))             // the JVM can't chdir, so the shell tracks it
    val background = mutableListOf<List<Process>>()
    while (true) {
        background.removeAll { job -> job.none { it.isAlive }.also { if (it) println("[background job done]") } }
        val line = readlnOrNull() ?: break
        println("msh> $line")
        val (stages, bg) = try { parse(line) } catch (e: SyntaxError) { System.err.println("msh: syntax error"); continue }
        if (stages.isEmpty()) continue
        val argv = stages[0].argv
        if (argv[0] == "exit") break
        if (argv[0] == "cd") { cwd = File(argv.getOrElse(1) { System.getProperty("user.home") }).let { if (it.isAbsolute) it else File(cwd, it.path) }; continue }
        val builders = stages.map { s ->
            ProcessBuilder(s.argv).directory(cwd).redirectError(Redirect.INHERIT).apply {
                s.input?.let { redirectInput(File(cwd, it)) }
                s.output?.let { redirectOutput(File(cwd, it)) }
            }
        }
        if (stages.last().output == null) builders.last().redirectOutput(Redirect.INHERIT)
        try {
            val procs = ProcessBuilder.startPipeline(builders)
            if (bg) { background += procs; println("[background pipeline of ${procs.size}]"); continue }
            val code = procs.map { it.waitFor() }.last()
            if (code != 0) println("[exit $code]")
        } catch (e: IOException) {
            System.err.println("msh: ${argv[0]}: ${e.message}")
        }
    }
    background.flatten().forEach { it.waitFor() }
    println("bye")
}
