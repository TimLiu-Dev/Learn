data class Jar(val path: String, val size: Long, val modified: Long)

data class Run(
    val jdk: String,
    val os: String,
    val arch: String,
    val classPath: List<Jar>,
    val compactHeaders: Boolean = false,
)

fun verdict(training: Run, production: Run): String {
    if (training.jdk != production.jdk) return "reject: different JDK"
    if (training.os != production.os || training.arch != production.arch) return "reject: different platform"
    if (production.classPath.any { !it.path.endsWith(".jar") }) return "reject: directory on class path"
    val prefix = production.classPath.take(training.classPath.size)
    if (prefix.map { it.path } != training.classPath.map { it.path }) return "reject: class path mismatch"
    for ((then, now) in training.classPath.zip(prefix)) {
        if (then != now) return "reject: jar changed: ${then.path}"     // size or timestamp differs
    }
    if (training.compactHeaders != production.compactHeaders) return "reject: flag mismatch"
    return "use"
}
