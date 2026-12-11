package com.streamtv.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FavoriteOrderTest {
    private val a = Channel("a", "A", "http://h/a")
    private val b = Channel("b", "B", "http://h/b")
    private val c = Channel("c", "C", "http://h/c")
    private val d = Channel("d", "D", "http://h/d")
    private fun names(list: List<Channel>) = list.joinToString("") { it.name }

    @Test fun noOrderKeepsThePlaylistOrder() =
        assertEquals("ABCD", names(listOf(a, b, c, d).inFavoriteOrder(emptyList())))

    @Test fun movedChannelsComeInTheSavedOrder() =
        assertEquals("CABD", names(listOf(a, b, c, d).inFavoriteOrder(listOf(c.key, a.key, b.key, d.key))))

    @Test fun aFavouriteAddedLaterGoesLast() =
        assertEquals("CAD", names(listOf(a, c, d).inFavoriteOrder(listOf(c.key, a.key))))

    @Test fun aSavedKeyNoLongerInTheListIsSkipped() =
        assertEquals("BA", names(listOf(a, b).inFavoriteOrder(listOf("gone", b.key, a.key))))

    // Owner, 11 Dec: carrying is a queue, not a swap: the others step one place and keep their order.
    @Test fun aChannelCarriedToTheFrontPushesTheOthersOnePlace() =
        assertEquals(listOf("e", "a", "b", "c", "d", "f"), listOf("a", "b", "c", "d", "e", "f").withMoved(4, 0))

    @Test fun aChannelCarriedBackPullsTheOnesBetweenForward() =
        assertEquals(listOf("b", "c", "d", "a", "e"), listOf("a", "b", "c", "d", "e").withMoved(0, 3))
}
