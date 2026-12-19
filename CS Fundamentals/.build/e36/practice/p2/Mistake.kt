data class Instr(val def: String?, val uses: List<String>)
data class Blk(val name: String, val code: List<Instr>, val succ: List<String>)

fun liveIn(blocks: List<Blk>): Map<String, Set<String>> {
    val live = blocks.associate { it.name to emptySet<String>() }.toMutableMap()
    for (b in blocks) {                                           // one forward pass, no fixed point
        val set = b.succ.flatMap { live.getValue(it) }.toMutableSet()
        for (i in b.code.asReversed()) {
            i.def?.let { set -= it }
            set += i.uses
        }
        live[b.name] = set
    }
    return live
}
