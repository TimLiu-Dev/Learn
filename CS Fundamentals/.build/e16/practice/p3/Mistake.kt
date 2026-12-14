sealed interface Rec
data class Begin(val tx: Int) : Rec
data class Write(val tx: Int, val block: String, val value: String) : Rec
data class Commit(val tx: Int) : Rec

fun recover(disk: Map<String, String>, journal: List<Rec>): Map<String, String> {
    val result = disk.toMutableMap()
    for (rec in journal) if (rec is Write) result[rec.block] = rec.value   // replays torn transactions too
    return result
}
