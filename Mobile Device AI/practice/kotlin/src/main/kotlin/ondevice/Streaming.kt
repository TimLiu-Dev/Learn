package ondevice

import kotlinx.coroutines.flow.Flow

/**
 * Lesson L04. Joins tokens that arrive close together into one string.
 *
 * - The first token starts a timer. After [windowMs] everything collected so far is emitted.
 * - If the model stalls, the waiting text must still appear when the timer ends.
 * - The last tokens must never be lost.
 *
 * Hint: channelFlow { } lets you launch a coroutine that delays and then sends.
 */
fun Flow<String>.coalesce(windowMs: Long): Flow<String> = TODO("Lesson L04")
