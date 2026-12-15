package com.streamtv.ui

/**
 * One rule for the category lists of Live TV, Movies and Series (owner, 15 Dec): a single press glides
 * the list to its centre; a held arrow steps at a steady pace and the list snaps, so no animation is
 * restarted on every key and the focused row stays in the middle.
 */
internal object ListPace {
    /** Two focus moves closer than this are a held arrow: the list snaps. */
    const val HELD_MS = 150L

    /** A held arrow steps at most this often. */
    const val STEP_MS = 90L

    fun snap(now: Long, lastMove: Long) = now - lastMove < HELD_MS

    /** A repeat that comes too soon after the last step is dropped; a fresh press never is. */
    fun skip(repeat: Boolean, now: Long, lastStep: Long) = repeat && now - lastStep < STEP_MS
}
