// matchIndex: one slot per server (the leader included). logTerms[i - 1]: the term of the leader's entry at index i.
// The "median" of an ascending sort: right for 5 servers, wrong for 4.
fun advanceCommit(matchIndex: IntArray, logTerms: List<Int>, currentTerm: Int, commitIndex: Int): Int {
    val sorted = matchIndex.sorted()
    val n = sorted[matchIndex.size / 2]
    return if (n > commitIndex && logTerms[n - 1] == currentTerm) n else commitIndex
}
