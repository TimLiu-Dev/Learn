import java.io.File

fun main() {
    val gcd = lowerAll(File("primes.mini").readText()).first { it.name == "gcd" }
    print(gcd)
    val lv = liveness(gcd)
    println("liveness converged after ${lv.rounds} rounds:")
    for (b in gcd.blocks) println("  ${b.label.padEnd(6)} -> ${gcd.succ(b).joinToString().padEnd(7)} in ${lv.liveIn[b.label]!!.sorted()}  out ${lv.liveOut[b.label]!!.sorted()}")

    val scale = lowerAll(File("scale.mini").readText()).first { it.name == "scale" }
    println("\nbefore:"); print(scale)
    val stats = optimise(scale)
    println("after:"); print(scale)
    println(stats)

    println("\nprimes.mini:")
    for (fn in lowerAll(File("primes.mini").readText())) println("  " + optimise(fn))
}
