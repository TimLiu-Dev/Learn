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

fun sourceSetsFor(leaf: String): List<String> =
    generateSequence(leaf) { parentOf[it] }.toList()

// Mistake: only looks in the leaf source set, so actuals in webMain or appleMain are missed
fun missingActuals(
    targets: Map<String, String>,
    expects: Set<String>,
    actuals: Map<String, Set<String>>,
): List<String> = targets.flatMap { (target, leaf) ->
    (expects - actuals[leaf].orEmpty()).sorted().map { "$target: $it" }
}
