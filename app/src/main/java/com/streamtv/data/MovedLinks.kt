package com.streamtv.data

/**
 * Providers change their links: the same channels come back from a refresh with other addresses, and an address is part
 * of [Channel.key], which favourites, locks and names are kept by. For the keys in [wanted], the old key to the new one:
 * the channel of the same name in the same category. Several of that name are matched in order, and only when as many
 * came as went; otherwise nothing is guessed.
 */
fun movedKeys(wanted: Set<String>, before: List<Channel>, after: List<Channel>): Map<String, String> {
    if (wanted.isEmpty() || before.isEmpty() || after.isEmpty()) return emptyMap()
    fun sign(c: Channel) = c.name + "\u0000" + c.group
    val mine = before.filter { it.key in wanted }
    val names = mine.mapTo(HashSet()) { it.name }
    val signs = mine.mapTo(HashSet()) { sign(it) }
    fun alike(list: List<Channel>) = list.filter { it.name in names && sign(it) in signs }.groupBy({ sign(it) }, { it.key })
    val old = alike(before)
    val new = alike(after)
    val moved = HashMap<String, String>()
    for ((sign, was) in old) {
        val now = new[sign].orEmpty()
        val gone = was.distinct() - now.toSet()
        val come = now.distinct() - was.toSet()
        if (gone.size == come.size) gone.zip(come).forEach { (from, to) -> if (from in wanted) moved[from] = to }
    }
    return moved
}

/** Whether a channel that does not answer may have the playlist downloaded again: at most once in ten minutes. */
fun rescueDue(now: Long, last: Long?): Boolean = last == null || now - last >= 10 * 60_000L
