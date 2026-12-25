package ondevice

/**
 * Lesson L08. Share of questions whose expected document is in the first [k] results.
 * results[i] belongs to expected[i].
 */
fun recallAtK(results: List<List<String>>, expected: List<String>, k: Int): Double =
    TODO("Lesson L08")

/**
 * Lesson L08. Word error rate: (substitutions + deletions + insertions) / words in [reference].
 * Ignore upper and lower case and punctuation, but keep the ' in "don't". The result can be above 1.0.
 * Hint: this is edit distance (Levenshtein) on words instead of letters.
 */
fun wordErrorRate(reference: String, hypothesis: String): Double = TODO("Lesson L08")

/**
 * Lesson L08. The 95% Wilson interval for a pass rate. With z = 1.96, p = passed/total, n = total:
 *   center = (p + z²/2n) / (1 + z²/n)
 *   half   = z * sqrt(p(1-p)/n + z²/4n²) / (1 + z²/n)
 */
fun passRateInterval(passed: Int, total: Int): ClosedFloatingPointRange<Double> =
    TODO("Lesson L08")
