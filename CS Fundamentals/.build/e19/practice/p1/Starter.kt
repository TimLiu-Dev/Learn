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
fun sourceSetsFor(leaf: String): List<String> = TODO("walk up parentOf")

/**
 * targets: target name -> its leaf source set, e.g. "jvm" to "jvmMain".
 * expects: names declared with `expect` in commonMain.
 * actuals: source set -> names it declares with `actual`.
 */
fun missingActuals(
    targets: Map<String, String>,
    expects: Set<String>,
    actuals: Map<String, Set<String>>,
): List<String> = TODO("for each target, which expects have no actual in its source sets?")
