package com.streamtv.ui

import com.streamtv.data.Channel
import org.junit.Assert.assertEquals
import org.junit.Test

class FilmPartsTest {
    private val list = "سلسلة افلام - Movie Series"
    private fun film(name: String, group: String = list) = Channel(id = name, name = name, url = "http://x/$name.mp4", group = group)

    /** Owner's photo, 9 Dec: Goblet of Fire's page showed Avengers and Chucky first, not the other Harry Potter films. */
    @Test fun sameListSameFirstWordsAreParts() {
        val goblet = film("Harry Potter and the Goblet of Fire (2005)")
        val titles = listOf(
            film("The Avengers (2012)"),
            film("Harry Potter and the Deathly Hallows: Part 2 (2011)"),
            goblet,
            film("Harry Potter and the Philosopher's Stone (2001)"),
            film("Cult of Chucky (2017)"),
            film("Harry Potter and the Prisoner of Azkaban (2004)"),
            film("Harry Potter and the Chamber of Secrets", group = "Kids")
        )
        assertEquals(
            listOf(
                "Harry Potter and the Philosopher's Stone (2001)",
                "Harry Potter and the Prisoner of Azkaban (2004)",
                "Harry Potter and the Deathly Hallows: Part 2 (2011)"
            ),
            MovieGenres.parts(goblet, titles).map { it.name }
        )
    }

    @Test fun leadingTheDoesNotMakeParts() {
        val knight = film("The Dark Knight (2008)")
        assertEquals(emptyList<String>(), MovieGenres.parts(knight, listOf(knight, film("The Dark Tower (2017)"))).map { it.name })
    }

    @Test fun numberedPartsStillFound() {
        val rocky = film("Rocky II (1979)")
        assertEquals(listOf("Rocky (1976)", "Rocky III (1982)"),
            MovieGenres.parts(rocky, listOf(film("Rocky III (1982)", group = "Action"), rocky, film("Rocky (1976)"))).map { it.name })
    }
}
