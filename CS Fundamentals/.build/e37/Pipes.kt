import java.io.File
import java.io.IOException

// msh's jobs from the JVM: the JDK does the fork/exec, pipe and dup2 work for you.
fun main() {
    // seq 1 10 | sort -rn | head -3
    val stages = ProcessBuilder.startPipeline(listOf(
        ProcessBuilder("seq", "1", "10"),
        ProcessBuilder("sort", "-rn"),
        ProcessBuilder("head", "-3"),
    ))
    print(stages.last().inputStream.bufferedReader().readText())
    println("exit codes: ${stages.map { it.waitFor() }}")

    // seq 5 > nums.txt, then sort -rn < nums.txt
    val nums = File.createTempFile("nums", ".txt").apply { deleteOnExit() }
    ProcessBuilder("seq", "5").redirectOutput(nums).start().waitFor()
    val sorted = ProcessBuilder("sort", "-rn").redirectInput(nums).start()
    println(sorted.inputStream.bufferedReader().readLines())

    // ls nope: a non-zero exit is a value, not an exception
    val ls = ProcessBuilder("ls", "nope").redirectErrorStream(true).start()   // 2>&1
    println("${ls.inputStream.bufferedReader().readText().trim()} [exit ${ls.waitFor()}]")

    // nosuchcmd: here the failed exec does throw
    try {
        ProcessBuilder("nosuchcmd").start()
    } catch (e: IOException) {
        println("IOException: ${e.message}")
    }
}
