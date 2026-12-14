data class Rep(val id: Int, val version: String, val ready: Boolean)

fun nextAction(want: Int, version: String, replicas: List<Rep>): String {
    TODO("split replicas into current (this version) and old, then apply the rules in order")
}
