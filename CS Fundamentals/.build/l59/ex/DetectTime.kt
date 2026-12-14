// How long after an outage starts does each page fire? Errors jump from 0 to `errorRate` at t = 0.
// A window of W minutes then holds errorRate * t / W of errors at minute t (until t = W),
// so a rule "rate over W > threshold" fires at t = W * threshold / errorRate.
const val BUDGET = 0.001                                  // a 99.9% SLO

// The short window crosses first, so the long window decides when the page fires.
fun fireAfter(errorRate: Double, longMin: Double, burn: Double): String {
    val threshold = burn * BUDGET
    if (errorRate <= threshold) return "never"
    val minutes = longMin * threshold / errorRate
    return if (minutes < 1) "%.0f s".format(minutes * 60) else "%.1f min".format(minutes)
}

fun main() {
    println("errors  burn   1h & 5m page   6h & 30m page")
    for (rate in listOf(1.0, 0.2, 0.05, 0.01, 0.008, 0.005)) {
        println("%5.1f%%  %4.0f   %12s   %13s".format(100 * rate, rate / BUDGET,
            fireAfter(rate, 60.0, 14.4), fireAfter(rate, 360.0, 6.0)))
    }
}
