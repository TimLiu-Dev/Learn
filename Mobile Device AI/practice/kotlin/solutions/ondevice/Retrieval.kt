package ondevice

import kotlin.math.roundToInt
import kotlin.math.sqrt

fun toInt8Unit(vector: FloatArray): ByteArray {
    var sum = 0f
    for (v in vector) sum += v * v
    val norm = sqrt(sum)
    if (norm == 0f) return ByteArray(vector.size)
    return ByteArray(vector.size) { (vector[it] / norm * 127f).roundToInt().toByte() }
}

fun topK(query: ByteArray, index: Map<String, ByteArray>, k: Int): List<String> =
    index.map { (id, vector) ->
        var dot = 0
        for (i in query.indices) dot += query[i] * vector[i]
        id to dot
    }.sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
        .take(k)
        .map { it.first }

fun fuseRankings(rankings: List<List<String>>, k: Int = 60): List<String> {
    val scores = mutableMapOf<String, Double>()
    for (ranking in rankings) {
        ranking.forEachIndexed { i, id -> scores[id] = (scores[id] ?: 0.0) + 1.0 / (k + i + 1) }
    }
    return scores.entries
        .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
        .map { it.key }
}
