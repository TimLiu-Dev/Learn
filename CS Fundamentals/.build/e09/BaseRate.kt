import java.util.Locale

fun pct(x: Double) = String.format(Locale.ROOT, "%5.1f%%", 100 * x)

fun report(name: String, tp: Int, fp: Int, fn: Int, tn: Int) {
    val accuracy = (tp + tn).toDouble() / (tp + fp + fn + tn)
    val precision = if (tp + fp == 0) 0.0 else tp.toDouble() / (tp + fp)
    val recall = if (tp + fn == 0) 0.0 else tp.toDouble() / (tp + fn)
    val f1 = if (precision + recall == 0.0) 0.0 else 2 * precision * recall / (precision + recall)
    println("$name TP=$tp FP=$fp FN=$fn TN=$tn")
    println("  accuracy ${pct(accuracy)}  precision ${pct(precision)}  recall ${pct(recall)}  F1 ${pct(f1)}")
}

fun main() {
    // 10,000 people, 1% have the disease. The test catches 90% of sick people (recall)
    // and wrongly flags 5% of healthy people (false positive rate).
    val people = 10_000
    val sick = people / 100                 // 100
    val healthy = people - sick             // 9,900
    val tp = sick * 90 / 100                // 90 sick people test positive
    val fp = healthy * 5 / 100              // 495 healthy people test positive
    report("the test:     ", tp, fp, sick - tp, healthy - fp)
    report("always 'no':  ", 0, 0, sick, healthy)

    // Precision is exactly L48's Bayes question: P(sick | positive)
    val bayes = 0.90 * 0.01 / (0.90 * 0.01 + 0.05 * 0.99)
    println("Bayes: P(sick | positive) = ${pct(bayes)}")
}
