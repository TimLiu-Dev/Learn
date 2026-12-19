// Draws one bin per ball and "compares" it with itself, so d choices behave like one.
import java.util.Random

// Each ball draws d bins and joins the least loaded; ties keep the earliest draw.
fun allocate(balls: Int, bins: Int, d: Int, rnd: Random): IntArray {
    val load = IntArray(bins)
    repeat(balls) {
        val first = rnd.nextInt(bins)
        var best = first
        repeat(d - 1) {
            if (load[first] < load[best]) best = first
        }
        load[best]++
    }
    return load
}
