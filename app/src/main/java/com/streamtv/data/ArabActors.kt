package com.streamtv.data

import java.text.Normalizer
import java.util.Locale

/** Arab actors: a category named after one of them is Arabic, whatever its titles' letters say. */
object ArabActors {
    /** Small capitals some playlists use ("ʜᴇᴠᴄ ʀᴀᴡ"); NFKD leaves them as they are. Before [names], which needs it. */
    private val SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘʀᴛᴜᴠᴡʏᴢ".zip("abcdefghijklmnoprtuvwyz").toMap()

    private val names = """
        mahmoud abdel aziz, محمود عبد العزيز
        karim abdel aziz, كريم عبد العزيز
        tamer hosny, تامر حسني
        mohamed ramadan, محمد رمضان
        mohamed emam, mohamed imam, محمد إمام
        mohamed saad, محمد سعد
        ahmed helmy, أحمد حلمي
        ahmed el sakka, ahmed elsakka, احمد السقا
        mohamed henedy, mohamed henidy, محمد هنيدي
        adel emam, adel imam, عادل امام
        ahmed zaki, أحمد ذكي, أحمد زكي
        souad hosny, سعاد حسني
        abdel halim hafez, abdelhalim hafez, عبد الحليم حافظ
        mahmoud yassin, محمود ياسين
        nour el sherif, nour elsherif, نور الشريف
        ismail yassin, إسماعيل ياسين
        naglaa fathy, نجلاء فتحي
        nadia el gendy, nadia elgendy, نادية الجندي
        duraid lahham, دريد لحام
    """.split(',', '\n').map(::normalize).filter { it.isNotEmpty() }

    /** Whether [group] holds an actor's name, as whole words. */
    fun isIn(group: String): Boolean {
        val words = " ${normalize(group)} "
        return names.any { " $it " in words }
    }

    /** Lower case, no accents or marks, one form per Arabic letter, single spaces: for matching only. */
    private fun normalize(value: String): String {
        val decomposed = Normalizer.normalize(value, Normalizer.Form.NFKD)
        val out = StringBuilder(decomposed.length)
        var pendingSpace = false
        for (raw in decomposed.lowercase(Locale.ROOT)) {
            val c = when (raw) {
                'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                'ى' -> 'ي'
                'ؤ' -> 'و'
                'ئ' -> 'ي'
                'ـ' -> continue // Arabic tatweel: "ويــاك" is "وياك"
                else -> SMALL_CAPS[raw] ?: raw
            }
            val type = Character.getType(c)
            if (type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()) continue
            if (c.isLetterOrDigit()) {
                if (pendingSpace && out.isNotEmpty()) out.append(' ')
                out.append(c)
                pendingSpace = false
            } else {
                pendingSpace = true
            }
        }
        return out.toString().trim()
    }
}
