import java.util.Random

// Each ball draws d bins and joins the least loaded; ties keep the earliest draw.
fun allocate(balls: Int, bins: Int, d: Int, rnd: Random): IntArray {
    val load = IntArray(bins)
    repeat(balls) {
        var best = rnd.nextInt(bins)
        repeat(d - 1) {
            val other = rnd.nextInt(bins)
            if (load[other] < load[best]) best = other       // strictly less: a tie keeps the earlier draw
        }
        load[best]++
    }
    return load
}
