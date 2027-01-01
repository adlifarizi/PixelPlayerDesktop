// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Adli Farizi and contributors

package com.kayoi.pixelplayerdesktop.utils.lyrics

import java.text.Normalizer
import java.util.Locale

internal object KatakanaLatinTransliterator {
    private const val COMBINING_MACRON = '\u0304'
    private const val COMBINING_DAKUTEN = '\u3099'
    private const val COMBINING_HANDAKUTEN = '\u309A'

    private const val HALFWIDTH_KANA =
        "ヲァィゥェォャュョッーアイウエオカキクケコサシスセソタチツテトナニヌネノハヒフヘホマミムメモヤユヨラリルレロワン"

    private val SINGLE_KANA = mapOf(
        'ア' to "a", 'イ' to "i", 'ウ' to "u", 'エ' to "e", 'オ' to "o",
        'カ' to "ka", 'キ' to "ki", 'ク' to "ku", 'ケ' to "ke", 'コ' to "ko",
        'ガ' to "ga", 'ギ' to "gi", 'グ' to "gu", 'ゲ' to "ge", 'ゴ' to "go",
        'サ' to "sa", 'シ' to "shi", 'ス' to "su", 'セ' to "se", 'ソ' to "so",
        'ザ' to "za", 'ジ' to "ji", 'ズ' to "zu", 'ゼ' to "ze", 'ゾ' to "zo",
        'タ' to "ta", 'チ' to "chi", 'ツ' to "tsu", 'テ' to "te", 'ト' to "to",
        'ダ' to "da", 'ヂ' to "dji", 'ヅ' to "dzu", 'デ' to "de", 'ド' to "do",
        'ナ' to "na", 'ニ' to "ni", 'ヌ' to "nu", 'ネ' to "ne", 'ノ' to "no",
        'ハ' to "ha", 'ヒ' to "hi", 'フ' to "fu", 'ヘ' to "he", 'ホ' to "ho",
        'バ' to "ba", 'ビ' to "bi", 'ブ' to "bu", 'ベ' to "be", 'ボ' to "bo",
        'パ' to "pa", 'ピ' to "pi", 'プ' to "pu", 'ペ' to "pe", 'ポ' to "po",
        'マ' to "ma", 'ミ' to "mi", 'ム' to "mu", 'メ' to "me", 'モ' to "mo",
        'ヤ' to "ya", 'ユ' to "yu", 'ヨ' to "yo",
        'ラ' to "ra", 'リ' to "ri", 'ル' to "ru", 'レ' to "re", 'ロ' to "ro",
        'ワ' to "wa", 'ヰ' to "wi", 'ヱ' to "we", 'ヲ' to "wo", 'ン' to "n",
        'ヴ' to "vu", 'ヷ' to "va", 'ヸ' to "vi", 'ヹ' to "ve", 'ヺ' to "vo",
        'ァ' to "~a", 'ィ' to "~i", 'ゥ' to "~u", 'ェ' to "~e", 'ォ' to "~o",
        'ヮ' to "~wa", 'ャ' to "~ya", 'ュ' to "~yu", 'ョ' to "~yo",
        'ヵ' to "~ka", 'ヶ' to "~ke"
    )

    private val COMBINED_KANA = mapOf(
        "キャ" to "kya", "キュ" to "kyu", "キョ" to "kyo", "キィ" to "kyi", "キェ" to "kye",
        "ギャ" to "gya", "ギュ" to "gyu", "ギョ" to "gyo", "ギィ" to "gyi", "ギェ" to "gye",
        "シャ" to "sha", "シュ" to "shu", "ショ" to "sho", "シェ" to "she",
        "ジャ" to "ja", "ジュ" to "ju", "ジョ" to "jo", "ジェ" to "je",
        "チャ" to "cha", "チュ" to "chu", "チョ" to "cho", "チェ" to "che",
        "ヂャ" to "dja", "ヂュ" to "dju", "ヂョ" to "djo", "ヂェ" to "dje",
        "ニャ" to "nya", "ニュ" to "nyu", "ニョ" to "nyo", "ニィ" to "nyi", "ニェ" to "nye",
        "ヒャ" to "hya", "ヒュ" to "hyu", "ヒョ" to "hyo", "ヒィ" to "hyi", "ヒェ" to "hye",
        "ビャ" to "bya", "ビュ" to "byu", "ビョ" to "byo", "ビィ" to "byi", "ビェ" to "bye",
        "ピャ" to "pya", "ピュ" to "pyu", "ピョ" to "pyo", "ピィ" to "pyi", "ピェ" to "pye",
        "ミャ" to "mya", "ミュ" to "myu", "ミョ" to "myo", "ミィ" to "myi", "ミェ" to "mye",
        "リャ" to "rya", "リュ" to "ryu", "リョ" to "ryo", "リィ" to "ryi", "リェ" to "rye",
        "ティ" to "ti", "テゥ" to "tu", "ディ" to "di", "デゥ" to "du",
        "セィ" to "si", "ゼィ" to "zi",
        "ファ" to "fa", "フィ" to "fi", "フェ" to "fe", "フォ" to "fo",
        "ヘゥ" to "hu"
    )

    private val APOSTROPHE_FOLLOWERS = setOf(
        'ア', 'イ', 'ウ', 'エ', 'オ',
        'ナ', 'ニ', 'ヌ', 'ネ', 'ノ',
        'ヤ', 'ユ', 'ヨ', 'ン', 'ヴ'
    )

    private val SOKUON_CONSONANT = mapOf(
        'カ' to "k", 'キ' to "k", 'ク' to "k", 'ケ' to "k", 'コ' to "k",
        'ガ' to "g", 'ギ' to "g", 'グ' to "g", 'ゲ' to "g", 'ゴ' to "g",
        'サ' to "s", 'シ' to "s", 'ス' to "s", 'セ' to "s", 'ソ' to "s",
        'ザ' to "z", 'ジ' to "z", 'ズ' to "z", 'ゼ' to "z", 'ゾ' to "z",
        'タ' to "t", 'チ' to "t", 'ツ' to "t", 'テ' to "t", 'ト' to "t",
        'ダ' to "d", 'ヂ' to "d", 'ヅ' to "d", 'デ' to "d", 'ド' to "d",
        'ナ' to "n", 'ニ' to "n", 'ヌ' to "n", 'ネ' to "n", 'ノ' to "n", 'ン' to "n",
        'ハ' to "h", 'ヒ' to "h", 'ヘ' to "h", 'ホ' to "h",
        'フ' to "f",
        'バ' to "b", 'ビ' to "b", 'ブ' to "b", 'ベ' to "b", 'ボ' to "b",
        'パ' to "p", 'ピ' to "p", 'プ' to "p", 'ペ' to "p", 'ポ' to "p",
        'マ' to "m", 'ミ' to "m", 'ム' to "m", 'メ' to "m", 'モ' to "m",
        'ヤ' to "y", 'ユ' to "y", 'ヨ' to "y",
        'ラ' to "r", 'リ' to "r", 'ル' to "r", 'レ' to "r", 'ロ' to "r",
        'ワ' to "w", 'ヰ' to "w", 'ヱ' to "w", 'ヲ' to "w",
        'ヴ' to "v", 'ヷ' to "v", 'ヸ' to "v", 'ヹ' to "v", 'ヺ' to "v"
    )

    fun transliterate(text: String): String {
        if (text.isEmpty()) return text

        val normalized = normalizeInput(text)
        val result = StringBuilder(normalized.length * 2)
        var index = 0

        while (index < normalized.length) {
            val char = normalized[index]

            if (char == 'ッ') {
                val next = normalized.getOrNull(index + 1)
                result.append(next?.let { SOKUON_CONSONANT[it] } ?: "~tsu")
                index++
                continue
            }

            val nextChar = normalized.getOrNull(index + 1)
            if (char == 'ン' && nextChar != null && nextChar in APOSTROPHE_FOLLOWERS) {
                result.append("n'")
                index++
                continue
            }

            if (index + 1 < normalized.length) {
                val combined = COMBINED_KANA[normalized.substring(index, index + 2)]
                if (combined != null) {
                    result.append(combined)
                    index += 2
                    continue
                }
            }

            when (char) {
                'ー' -> result.append(COMBINING_MACRON)
                '。' -> result.append('.')
                '、' -> result.append(',')
                'ヽ', 'ヾ' -> Unit
                else -> result.append(SINGLE_KANA[char] ?: char)
            }
            index++
        }

        return Normalizer.normalize(result.toString(), Normalizer.Form.NFC)
            .lowercase(Locale.ROOT)
    }

    private fun normalizeInput(text: String): String {
        val converted = if (text.any { it in '\uFF61'..'\uFF9F' }) {
            buildString(text.length) {
                for (char in text) {
                    when (char) {
                        in '\uFF66'..'\uFF9D' -> append(HALFWIDTH_KANA[char - '\uFF66'])
                        '\uFF61' -> append('。')
                        '\uFF62' -> append('「')
                        '\uFF63' -> append('」')
                        '\uFF64' -> append('、')
                        '\uFF65' -> append('・')
                        '\uFF9E' -> append(COMBINING_DAKUTEN)
                        '\uFF9F' -> append(COMBINING_HANDAKUTEN)
                        else -> append(char)
                    }
                }
            }
        } else {
            text
        }
        return Normalizer.normalize(converted, Normalizer.Form.NFC)
    }
}
