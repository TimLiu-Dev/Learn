// Adding and removing items on two offline phones: a plain set, a 2P-Set and an add-wins OR-Set.

/** State-based observed-remove set: every add gets a unique tag; a remove tombstones the tags it has seen. */
class OrSet(private val replica: String) {
    private var counter = 0
    val adds = sortedMapOf<String, MutableSet<String>>()    // element -> every tag ever added for it
    val tombstones = sortedSetOf<String>()                   // tags that some remove has seen

    fun add(e: String) { adds.getOrPut(e) { sortedSetOf() } += "$replica:${++counter}" }
    fun remove(e: String) { tombstones += adds[e].orEmpty() }    // only the tags observed here
    fun contains(e: String) = adds[e].orEmpty().any { it !in tombstones }
    fun elements() = adds.keys.filter(::contains)
    fun merge(o: OrSet) {
        for ((e, tags) in o.adds) adds.getOrPut(e) { sortedSetOf() } += tags
        tombstones += o.tombstones
    }
    fun copyAs(name: String) = OrSet(name).also { it.merge(this) }
}

/** Two-phase set: an added set and a removed set of values. Once removed, gone for good. */
class TwoPSet {
    val added = sortedSetOf<String>()
    val removed = sortedSetOf<String>()
    fun elements() = added.filter { it !in removed }
    fun merge(o: TwoPSet) { added += o.added; removed += o.removed }
}

fun main() {
    println("== A plain set merged by union: A removes eggs, B still has them")
    val pa = sortedSetOf("eggs", "milk")
    val pb = sortedSetOf("eggs", "milk")
    pa -= "eggs"
    pa += pb
    println("A after syncing with B: $pa  (the removed eggs came back)")

    println("== 2P-Set: A removes milk, then the user adds milk again")
    val t = TwoPSet()
    t.added += listOf("eggs", "milk"); t.removed += "milk"; t.added += "milk"
    println("elements: ${t.elements()}  (a removed value can never return)")

    println("== OR-Set: start in sync, then A removes milk while B adds milk again, offline")
    val a = OrSet("A"); a.add("eggs"); a.add("milk")
    val b = a.copyAs("B")
    a.remove("milk")
    b.add("milk")
    println("A sees ${a.elements()}, B sees ${b.elements()}")
    a.merge(b); b.merge(a)
    println("after sync both see ${a.elements()} and ${b.elements()}")
    println("milk's tags: ${a.adds["milk"]}, tombstones: ${a.tombstones}  (B's new tag was never observed by A's remove)")

    println("== The price: tombstones")
    val c = OrSet("C")
    repeat(10_000) { c.add("milk"); c.remove("milk") }
    c.add("bread")
    println("visible: ${c.elements()}; tags stored: ${c.adds.values.sumOf { it.size }}; tombstones: ${c.tombstones.size}")
}
