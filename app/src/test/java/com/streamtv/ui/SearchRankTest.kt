package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Search by name only, symbols ignored, closest first (owner, 9 Dec: "go!" buried "Go!" under other titles). */
class SearchRankTest {
    @Test fun symbolsAreIgnored() {
        assertEquals(0, searchRank("Go!", "go"))
        assertEquals(0, searchRank("Go!", "go!"))
        assertEquals(0, searchRank("Spider-Man", "spider man"))
    }

    @Test fun closerMatchesRankFirst() {
        assertEquals(0, searchRank("GO", "go"))
        assertEquals(1, searchRank("Go! Go! Cory Carson", "go"))
        assertEquals(2, searchRank("Danny Go!", "go"))
        assertEquals(3, searchRank("Mango TV", "go"))
    }

    @Test fun noMatchIsNull() {
        assertNull(searchRank("Shameless", "go"))
        assertNull(searchRank("Always Home", "go"))
        assertNull(searchRank("Go!", "!!"))
    }

    @Test fun sortsClosestThenShortest() {
        val names = listOf("Mango TV", "Go! Go! Cory Carson", "Danny Go!", "Go! (2020)", "Go!")
        assertEquals(listOf("Go!", "Go! (2020)", "Go! Go! Cory Carson", "Danny Go!", "Mango TV"),
            names.sortedWith(searchOrder("go") { it }))
    }

    @Test fun arabicMarksDoNotSplitWords() {
        assertEquals(0, searchRank("الدَّحيح", "الدحيح"))
    }
}
