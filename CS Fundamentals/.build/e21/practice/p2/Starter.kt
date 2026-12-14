const val INF = Long.MAX_VALUE

data class Version(val value: Int, val begin: Long, var end: Long = INF)    // visible during [begin, end)

fun visible(v: Version, snapshot: Long): Boolean = TODO("committed at or before the snapshot, and not yet replaced at it")

fun read(chain: List<Version>, snapshot: Long): Int? = TODO("the value of the version visible at snapshot, or null")

fun install(chain: MutableList<Version>, value: Int, commitTs: Long, start: Long): Boolean =
    TODO("first committer wins; otherwise close the newest version and append the new one")

fun vacuum(chain: MutableList<Version>, horizon: Long): Int = TODO("remove versions with end <= horizon; return the count")
