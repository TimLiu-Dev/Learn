data class Jar(val path: String, val size: Long, val modified: Long)

data class Run(
    val jdk: String,
    val os: String,
    val arch: String,
    val classPath: List<Jar>,
    val compactHeaders: Boolean = false,
)

fun verdict(training: Run, production: Run): String {
    TODO("check the six rules in order; return \"use\" or \"reject: <reason>\"")
}
