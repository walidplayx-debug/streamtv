package com.streamtv.data

/**
 * Imgur, where two thirds of the public logos are kept, answers a blocked country (the UK since September 2025, or a VPN
 * through it) with one and the same picture for every address: "Content not viewable in your region" (owner, 23 Dec:
 * purple tiles). It is told by that, not by its look, so a new picture is found too: it also comes for the logo of a
 * channel that has nothing to do with this one ([isBlocked]'s control), which a group's shared logo (BBC) never does.
 *
 * Prints are short marks of a picture's bytes; [known] holds those found before, [keep] saves a new one.
 */
class BlockedPictures(known: Set<String>, private val keep: (print: String) -> Unit) {
    private val blocked = known.toHashSet()
    /** The last pictures seen, and the address each came from. */
    private val seen = object : LinkedHashMap<String, String>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>) = size > 200
    }
    private val checks = HashMap<String, Int>()
    private var checked = false
    private var restUntil = 0L

    /** While blocked, Imgur is asked again only once a minute, not for every tile. */
    @Synchronized fun resting(now: Long): Boolean = now < restUntil

    /**
     * Whether the picture with this [print], got from [address], is the one shown instead of all. Looked into with one
     * more small picture ([control], the print of an unrelated logo, null when there is none) for the first picture after
     * the app starts, and for one that comes from a second address; at most three times for the same picture.
     */
    @Synchronized fun isBlocked(address: String, print: String, now: Long, control: () -> String?): Boolean {
        if (print !in blocked) {
            val before = seen.put(print, address)
            if (checked && (before == null || before == address)) return false
            val times = checks[print] ?: 0
            if (times >= 3) return false
            val other = control() ?: return false
            checked = true
            checks[print] = times + 1
            if (other != print) return false
            blocked += print
            keep(print)
        }
        restUntil = now + 60_000L
        return true
    }
}
