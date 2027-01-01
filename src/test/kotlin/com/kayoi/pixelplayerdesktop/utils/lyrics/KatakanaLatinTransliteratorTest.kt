// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals

class KatakanaLatinTransliteratorTest {
    @Test
    fun transliteratesKatakana() {
        assertEquals("katakana", KatakanaLatinTransliterator.transliterate("カタカナ"))
        assertEquals("kōhī", KatakanaLatinTransliterator.transliterate("コーヒー"))
        assertEquals("kya", KatakanaLatinTransliterator.transliterate("キャ"))
        assertEquals("fa", KatakanaLatinTransliterator.transliterate("ファ"))
        assertEquals("ti", KatakanaLatinTransliterator.transliterate("ティ"))
        assertEquals("kka", KatakanaLatinTransliterator.transliterate("ッカ"))
        assertEquals("kon'nichiha", KatakanaLatinTransliterator.transliterate("コンニチハ"))
        assertEquals("pa", KatakanaLatinTransliterator.transliterate("パ"))
    }

    @Test
    fun transliteratesHalfwidthKatakana() {
        assertEquals("aiueo", KatakanaLatinTransliterator.transliterate("ｱｲｳｴｵ"))
        assertEquals("gagigu", KatakanaLatinTransliterator.transliterate("ｶﾞｷﾞｸﾞ"))
        assertEquals("papi", KatakanaLatinTransliterator.transliterate("ﾊﾟﾋﾟ"))
    }
}
