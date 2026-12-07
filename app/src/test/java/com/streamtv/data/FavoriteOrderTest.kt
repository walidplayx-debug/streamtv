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

    // Owner, 7 Dec: a channel put down ran away when the next one was brought beside it (each step was an insert,
    // so a whole row slid). Carrying is now a swap from the order before the lift: only two tiles change.
    @Test fun bringingAChannelBesideAnotherLeavesItInPlace() {
        val grid = listOf("a", "b", "c", "d", "e", "f", "g", "h")
        // "b" was put at 1; "g" (6) is carried up a row to 2: "b" stays at 1.
        assertEquals(listOf("a", "b", "g", "d", "e", "f", "c", "h"), grid.withSwapped(6, 2))
    }

    @Test fun onlyTheTwoTilesChange() {
        val grid = listOf("a", "b", "c", "d", "e", "f", "g", "h")
        assertEquals(6, grid.zip(grid.withSwapped(7, 0)).count { it.first == it.second })
    }
}
