package com.foxses.quran

import java.text.Normalizer

/**
 * Surah search that forgives spelling: "বাকারা", "বাক্বারা", "baqara", "bakara",
 * "البقرة" and "2" / "২" all find Al-Baqarah; "কাহাফ" finds আল-কাহফ and
 * "ফাতেহা" finds আল-ফাতিহা through the consonant skeleton.
 *
 * Order: names before meanings, spelled matches before skeleton matches, and a
 * name that ends with the query before one that merely contains it.
 */
object Search {
    // Accents on Latin letters and Arabic vowel marks. Bangla signs stay here: they carry vowels.
    private val marks = Regex("[\\u0300-\\u036F\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]+")
    private val notLetter = Regex("[^\\p{L}\\p{M}\\p{N}]+")
    // Bangla vowel signs and independent vowels, Latin vowels: dropped for the skeleton.
    private val vowels = Regex("[\\u0985-\\u0994\\u09BE-\\u09CCaeiouy]")

    /** Lower-cased, without punctuation, spaces or Arabic/Latin marks, with look-alike sounds merged. */
    fun fold(s: String): String {
        var t = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        t = t.map { c -> if (c in '০'..'৯') '0' + (c - '০') else c }.joinToString("")
        t = t.replace(marks, "").replace(notLetter, "")
        // Bangla: ব/য-phala and hasanta, nukta, long/short vowels, look-alike consonants.
        t = t.replace("্ব", "").replace("্য", "").replace("্", "").replace("়", "")
            .replace('ী', 'ি').replace('ূ', 'ু').replace('ঈ', 'ি').replace('ই', 'ি').replace('ঊ', 'ু').replace('উ', 'ু')
            .replace('শ', 'স').replace('ষ', 'স').replace('ছ', 'স').replace('ণ', 'ন').replace('য', 'জ')
        // Latin: common transliteration variants.
        t = t.replace('q', 'k').replace('y', 'i').replace("sh", "s").replace("th", "t").replace("dh", "d")
            .replace("ee", "i").replace("oo", "u").replace("aa", "a").replace("ou", "u")
        // Arabic: alef forms and taa marbuta.
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ٱ', 'ا').replace('ة', 'ه')
        return t
    }

    /** [fold] without vowels: "কাহাফ" and "কাহফ" both become "কহফ". */
    fun skeleton(folded: String): String = folded.replace(vowels, "")

    fun filter(surahs: List<Surah>, query: String): List<Surah> {
        val q = fold(query)
        if (q.isEmpty()) return surahs
        q.toIntOrNull()?.let { n -> return surahs.filter { it.id == n || it.id.toString().startsWith(q) } }
        val qs = skeleton(q)

        // keys / skeletons = [bangla name, latin name, bangla meaning, arabic name, english meaning]
        fun score(s: Surah): Int {
            var best = Int.MAX_VALUE
            for (i in s.keys.indices) {
                val meaningPenalty = if (i == 2 || i == 4) 10 else 0
                val k = s.keys[i]
                val ks = s.skeletons[i]
                val sc = when {
                    k.endsWith(q) -> 0
                    k.contains(q) -> 1
                    qs.length >= 2 && ks.endsWith(qs) -> 2
                    qs.length >= 2 && ks.contains(qs) -> 3
                    else -> continue
                } + meaningPenalty
                if (sc < best) best = sc
            }
            return best
        }
        return surahs.map { it to score(it) }.filter { it.second != Int.MAX_VALUE }.sortedBy { it.second }.map { it.first }
    }
}
