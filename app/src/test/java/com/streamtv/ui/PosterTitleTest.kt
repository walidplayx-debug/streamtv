package com.streamtv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PosterTitleTest {
    /** Owner's photos, 8 Dec: the provider's year, season mark and repeated name showed under posters. */
    @Test fun dropsWhatTheProviderAdds() {
        assertEquals("عنبر الموت", posterTitle("عنبر الموت (2026) S01 عنبر الموت (2026)"))
        assertEquals("رفوج", posterTitle("رفوج S01 رفوج"))
        assertEquals("بدم بارد", posterTitle("بدم بارد 2025"))
        assertEquals("صولو", posterTitle("صولو (2025)"))
        assertEquals("Dune", posterTitle("AR | Dune [Multi-Sub] (2021)"))
    }

    @Test fun namesALaterPart() {
        // Owner, 9 Dec: a later part is only its number ("أشغال شقة 2", not "الجزء الثاني").
        assertEquals("عنبر الموت 2", posterTitle("عنبر الموت S02 عنبر الموت"))
        assertEquals("فلوجة 2", posterTitle("فلوجة 2 S02 فلوجة 2"))
        assertEquals("صلاح وفاتي 2", posterTitle("صلاح وفاتي2 S02 صلاح وفاتي2"))
        assertEquals("أشغال شقة 2", posterTitle("أشغال شقة الجزء الثاني"))
        assertEquals("الهيبة 3", posterTitle("الهيبة الجزء 3"))
        assertEquals("Dark 3", posterTitle("Dark S03"))
    }

    /** Owner, 8 Dec: two names, the Latin one on top, the Arabic one under it, the part as a number. */
    @Test fun twoNamesGoOnTwoLines() {
        assertEquals("Teşkilat 3\nالمنظمة 3", posterTitle("Teşkilat - المنظمة الجزء الثالث"))
        assertEquals("Teşkilat 3\nالمنظمة 3", posterTitle("Teşkilat - المنظمة S03 Teşkilat"))
        assertEquals("Teşkilat\nالمنظمة", posterTitle("Teşkilat - المنظمة"))
        assertEquals("Daha 17\nفي السابعة عشر", posterTitle("Daha 17 - في السابعة عشر"))
        assertEquals("Mission - Impossible", posterTitle("Mission - Impossible"))
    }

    @Test fun keepsATitlesOwnName() {
        assertEquals("سبايدر مان العودة", posterTitle("سبايدر مان العودة"))
        assertEquals("Dune: Part Two", posterTitle("Dune: Part Two"))
        assertEquals("Open Season 2", posterTitle("Open Season 2"))
        assertEquals("Blade Runner 2049", posterTitle("Blade Runner 2049"))
        assertEquals("Wonder Woman 1984", posterTitle("Wonder Woman 1984"))
        assertEquals("2012", posterTitle("2012"))
    }
}
