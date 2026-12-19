data class Instr(val def: String?, val uses: List<String>)
data class Blk(val name: String, val code: List<Instr>, val succ: List<String>)

fun liveIn(blocks: List<Blk>): Map<String, Set<String>> {
    val live = blocks.associate { it.name to emptySet<String>() }.toMutableMap()
    do {
        var changed = false
        for (b in blocks.asReversed()) {                          // any order works; backwards converges sooner
            val set = b.succ.flatMap { live.getValue(it) }.toMutableSet()   // live at the end of the block
            for (i in b.code.asReversed()) {
                i.def?.let { set -= it }
                set += i.uses
            }
            if (set != live[b.name]) { live[b.name] = set; changed = true }
        }
    } while (changed)
    return live
}
