import java.util.Random

// Each ball draws d bins and joins the least loaded; ties keep the earliest draw.
fun allocate(balls: Int, bins: Int, d: Int, rnd: Random): IntArray {
    TODO("for each ball: best = rnd.nextInt(bins), then d - 1 more draws, keep the less loaded, then load[best]++")
}
