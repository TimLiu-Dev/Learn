data class Instr(val def: String?, val uses: List<String>)
data class Blk(val name: String, val code: List<Instr>, val succ: List<String>)

fun liveIn(blocks: List<Blk>): Map<String, Set<String>> =
    TODO("start every set empty; recompute each block from its successors until no set changes")
