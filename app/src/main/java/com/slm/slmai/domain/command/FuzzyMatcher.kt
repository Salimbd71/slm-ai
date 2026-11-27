package com.slm.slmai.domain.command

import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object FuzzyMatcher {

    /**
     * Normalizes noisy speech-recognition output, Bangla/Banglish variants, and punctuation.
     */
    fun normalize(input: String): String {
        return input
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[\"'`’“”.,!?।|()\\[\\]{}:;]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Transliterates Bengali Unicode script into approximate Latin phonetics so
     * Bangla speech recognition output like "হোয়াটসঅ্যাপ" or "নেটফ্লিক্স" matches English app names.
     */
    fun transliterateBanglaToLatin(input: String): String {
        if (!containsBanglaScript(input)) return normalize(input)
        val sb = StringBuilder()
        var i = 0
        while (i < input.length) {
            val twoChar = if (i + 1 < input.length) input.substring(i, i + 2) else null
            val twoMapped = twoChar?.let { BANGLA_PHONETIC_MAP[it] }
            if (twoMapped != null) {
                sb.append(twoMapped)
                i += 2
                continue
            }
            val ch = input[i]
            val oneMapped = BANGLA_PHONETIC_MAP[ch.toString()]
            if (oneMapped != null) {
                sb.append(oneMapped)
            } else if (ch.isLetterOrDigit() || ch.isWhitespace()) {
                sb.append(ch)
            } else {
                sb.append(' ')
            }
            i += 1
        }
        return normalize(sb.toString())
    }

    /**
     * Normalizes phonetic English/Banglish mispronunciations for robust token comparison.
     */
    fun phoneticNormalize(input: String): String {
        var text = transliterateBanglaToLatin(input)
        val replacements = listOf(
            "ph" to "f",
            "wh" to "w",
            "ck" to "k",
            "oo" to "u",
            "ee" to "i",
            "aa" to "a",
            "th" to "t",
            "sh" to "s",
            "ch" to "c",
            "z" to "s",
            "v" to "b",
            "q" to "k",
            "x" to "ks",
        )
        for ((from, to) in replacements) {
            text = text.replace(from, to)
        }
        return text.replace(Regex("(.)\\1+"), "$1")
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length

        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)

        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(
                    min(curr[j - 1] + 1, prev[j] + 1),
                    prev[j - 1] + cost,
                )
            }
            curr.copyInto(prev)
        }
        return prev[b.length]
    }

    /**
     * Returns similarity in [0.0, 1.0] combining direct normalized, Bangla transliterated,
     * and phonetic Levenshtein scores.
     */
    fun similarity(source: String, target: String): Float {
        val s1 = normalize(source)
        val t1 = normalize(target)
        if (s1.isEmpty() || t1.isEmpty()) return 0f
        if (s1 == t1) return 1f

        val maxLen1 = max(s1.length, t1.length)
        val directScore = 1f - (levenshtein(s1, t1).toFloat() / maxLen1.toFloat())

        val s2 = phoneticNormalize(s1)
        val t2 = phoneticNormalize(t1)
        val maxLen2 = max(s2.length, t2.length).coerceAtLeast(1)
        val phoneticScore = 1f - (levenshtein(s2, t2).toFloat() / maxLen2.toFloat())

        return max(directScore, phoneticScore * 0.96f).coerceIn(0f, 1f)
    }

    fun containsBanglaScript(text: String): Boolean =
        text.any { it in '\u0980'..'\u09FF' }

    private val BANGLA_PHONETIC_MAP: Map<String, String> = mapOf(
        "অ" to "o", "আ" to "a", "ই" to "i", "ঈ" to "i", "উ" to "u", "ঊ" to "u",
        "ঋ" to "ri", "এ" to "e", "ঐ" to "oi", "ও" to "o", "ঔ" to "ou",
        "া" to "a", "ি" to "i", "ী" to "i", "ু" to "u", "ূ" to "u",
        "ৃ" to "ri", "ে" to "e", "ৈ" to "oi", "ো" to "o", "ৌ" to "ou",
        "ক" to "k", "খ" to "kh", "গ" to "g", "ঘ" to "gh", "ঙ" to "ng",
        "চ" to "c", "ছ" to "ch", "জ" to "j", "ঝ" to "jh", "ঞ" to "n",
        "ট" to "t", "ঠ" to "th", "ড" to "d", "ঢ" to "dh", "ণ" to "n",
        "ত" to "t", "থ" to "th", "দ" to "d", "ধ" to "dh", "ন" to "n",
        "প" to "p", "ফ" to "f", "ব" to "b", "ভ" to "bh", "ম" to "m",
        "য" to "j", "র" to "r", "ল" to "l", "শ" to "s", "ষ" to "s",
        "স" to "s", "হ" to "h", "য়" to "y", "ড়" to "r", "ঢ়" to "rh",
        "ং" to "ng", "ঃ" to "h", "ঁ" to "", "ৎ" to "t", "্" to "", "্য" to "y",
        "০" to "0", "১" to "1", "২" to "2", "৩" to "3", "৪" to "4",
        "৫" to "5", "৬" to "6", "৭" to "7", "৮" to "8", "৯" to "9",
    )
}
