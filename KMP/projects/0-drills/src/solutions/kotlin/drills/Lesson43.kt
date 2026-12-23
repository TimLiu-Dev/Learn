package drills

fun isInRollout(flag: String, userId: String, percent: Int): Boolean {
    var hash = 2166136261u
    for (byte in "$flag:$userId".encodeToByteArray()) {
        hash = (hash xor byte.toUByte().toUInt()) * 16777619u
    }
    return (hash % 100u).toInt() < percent
}
