package drills

/**
 * Decide who gets a feature during a staged rollout.
 *  - The same user and flag always give the same answer, on Android, iOS and after reinstalling.
 *  - Raising percent only ADDS users; nobody who had the feature loses it.
 *  - Different flags pick different users.
 *  - 0 means nobody, 100 means everybody.
 *
 * Do not use hashCode(): nothing promises the same value on every platform.
 * Hash "$flag:$userId" with 32-bit FNV-1a over its UTF-8 bytes:
 *    hash = 2166136261; for each byte: hash = (hash xor byte) * 16777619
 * and use hash % 100 as the user's bucket (treat the hash as unsigned).
 */
fun isInRollout(flag: String, userId: String, percent: Int): Boolean = TODO("Lesson 43")
