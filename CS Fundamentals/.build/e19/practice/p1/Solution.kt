val parentOf = mapOf(
    "jvmMain" to "commonMain",
    "wasmJsMain" to "webMain",
    "jsMain" to "webMain",
    "webMain" to "commonMain",
    "iosArm64Main" to "iosMain",
    "iosMain" to "appleMain",
    "appleMain" to "nativeMain",
    "nativeMain" to "commonMain",
)

/** The leaf and its ancestors, leaf first, ending with "commonMain". */
fun sourceSetsFor(leaf: String): List<String> =
    generateSequence(leaf) { parentOf[it] }.toList()

/**
 * targets: target name -> its leaf source set, e.g. "jvm" to "jvmMain".
 * expects: names declared with `expect` in commonMain.
 * actuals: source set -> names it declares with `actual`.
 */
fun missingActuals(
    targets: Map<String, String>,
    expects: Set<String>,
    actuals: Map<String, Set<String>>,
): List<String> = targets.flatMap { (target, leaf) ->
    val provided = sourceSetsFor(leaf).flatMap { actuals[it].orEmpty() }.toSet()
    (expects - provided).sorted().map { "$target: $it" }
}
