// Parallelism inside a core (ILP), across GPU lanes (SIMT), and why matmul suits GPUs.
fun sum1(a: DoubleArray): Double {                       // one chain: each add waits for the last
    var s = 0.0
    for (x in a) s += x
    return s
}

fun sum4(a: DoubleArray): Double {                       // four independent chains, combined at the end
    var s0 = 0.0; var s1 = 0.0; var s2 = 0.0; var s3 = 0.0
    var i = 0
    while (i < a.size) { s0 += a[i]; s1 += a[i + 1]; s2 += a[i + 2]; s3 += a[i + 3]; i += 4 }
    return (s0 + s1) + (s2 + s3)
}

fun nsPerAdd(f: (DoubleArray) -> Double, a: DoubleArray, reps: Int): Double {
    var sink = 0.0
    val t0 = System.nanoTime()
    repeat(reps) { sink += f(a) }
    val ns = (System.nanoTime() - t0).toDouble() / (reps.toLong() * a.size)
    if (sink == 42.0) println()                          // keep the result alive
    return ns
}

// One warp of 32 lanes runs: 5 common instructions, then if (cond) 20 instructions else 20 others.
fun warp(cond: (Int) -> Boolean): String {
    val lanes = (0 until 32).map(cond)
    val issued = 5 + (if (lanes.any { it }) 20 else 0) + (if (lanes.any { !it }) 20 else 0)
    val useful = 32 * 25                                 // every lane needs 25 instructions
    return "%2d issued, %5.1f%% of lane slots useful".format(issued, 100.0 * useful / (32 * issued))
}

fun main() {
    val a = DoubleArray(4096) { (it % 7).toDouble() }    // 32 KiB: stays in L1
    repeat(5) { round ->                                 // early rounds include JIT warm-up
        val one = nsPerAdd(::sum1, a, 20_000)
        val four = nsPerAdd(::sum4, a, 20_000)
        println("round $round: 1 accumulator %.3f ns/add, 4 accumulators %.3f ns/add".format(one, four))
    }
    println("same sums: ${sum1(a) == sum4(a)}")

    println("all lanes agree:      " + warp { true })
    println("one lane differs:     " + warp { it == 7 })
    println("odd and even lanes:   " + warp { it % 2 == 0 })

    val n = 1024.0
    println("vector add  flops/byte = %.3f".format(n / (3 * 8 * n)))              // c[i] = a[i] + b[i]
    println("matmul 1024 flops/byte = %.1f".format(2 * n * n * n / (3 * 8 * n * n))) // read A, B; write C once
}
