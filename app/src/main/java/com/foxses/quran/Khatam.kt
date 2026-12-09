package com.foxses.quran

import android.content.Context

/**
 * A khatam the reader chose to start: reading the whole Quran through. It has its
 * own mark (page and line read up to), separate from the everyday reading mark, so
 * reading one surah on the side never changes it. Nothing is counted unless a
 * khatam is running. Kept only on the phone, like the bookmark.
 */
object Khatam {
    private const val PREFS = "khatam"

    /** Running index of each text line through the mushaf: lineBefore[p] = text lines on pages before p. */
    private var lineBefore: IntArray? = null
    /** First and last running line index of each surah (index = surah id). */
    private var surahFirst: IntArray? = null
    private var surahLast: IntArray? = null

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun active(context: Context): Boolean = prefs(context).getBoolean("active", false)

    /** How many khatams have been completed. */
    fun completed(context: Context): Int = prefs(context).getInt("completed", 0)

    /** Where the khatam has been read up to; null right after it starts. */
    fun mark(context: Context): Mark? {
        val p = prefs(context)
        val page = p.getInt("page", 0)
        if (!active(context) || page !in 1..Mushaf.PAGE_COUNT) return null
        return Mark(page, p.getInt("line", 1).coerceIn(1, Mushaf.LINES))
    }

    /** Starts a khatam, from the beginning or already read up to [from]. */
    fun start(context: Context, from: Mark?) {
        prefs(context).edit().putBoolean("active", true).putLong("since", System.currentTimeMillis())
            .putInt("page", from?.page ?: 0).putInt("line", from?.line ?: 0).apply()
    }

    /** When the running khatam was started (ms since 1970). */
    fun since(context: Context): Long = prefs(context).getLong("since", System.currentTimeMillis())

    /** Ends the running khatam without counting it; completed khatams stay. */
    fun stop(context: Context) {
        prefs(context).edit().putBoolean("active", false).remove("page").remove("line").apply()
    }

    /**
     * Records that the khatam has been read up to [m]. Returns true when that is the
     * last line of the Quran: the khatam is complete, counted, and ends.
     */
    fun setMark(context: Context, m: Mark): Boolean {
        if (!active(context)) return false
        val last = Mushaf.loaded && m.page == Mushaf.PAGE_COUNT && m.line >= lastTextLine(Mushaf.PAGE_COUNT)
        if (last) {
            prefs(context).edit().putBoolean("active", false).remove("page").remove("line")
                .putInt("completed", completed(context) + 1).apply()
            return true
        }
        prefs(context).edit().putInt("page", m.page).putInt("line", m.line).apply()
        return false
    }

    fun lastTextLine(page: Int): Int =
        Mushaf.page(page).rows.filter { it.type == 'W' }.maxOfOrNull { it.line } ?: Mushaf.LINES

    /** Share of the Quran's text lines read in this khatam, 0–100 (by page alone until the text is loaded). */
    fun percent(context: Context): Int {
        val m = mark(context) ?: return 0
        val pos = position(m) ?: return ((m.page - 1) * 100 / Mushaf.PAGE_COUNT)
        return (pos.toLong() * 100 / total()).toInt().coerceIn(0, 100)
    }

    /** Share of a surah read in this khatam, 0–100; null when no khatam runs or the text isn't loaded. */
    fun surahPercent(context: Context, surah: Int): Int? {
        if (!active(context) || !index()) return null
        val first = surahFirst!![surah]; val last = surahLast!![surah]
        if (last < first) return null
        val pos = mark(context)?.let { position(it) } ?: return 0
        return when {
            pos >= last -> 100
            pos < first -> 0
            else -> ((pos - first + 1).toLong() * 100 / (last - first + 1)).toInt().coerceIn(1, 99)
        }
    }

    /** Running index (1-based) of the last text line at or before [m]. */
    private fun position(m: Mark): Int? {
        if (!index()) return null
        val onPage = Mushaf.page(m.page).rows.count { it.type == 'W' && it.line <= m.line }
        return lineBefore!![m.page] + onPage
    }

    private fun total(): Int = lineBefore!![Mushaf.PAGE_COUNT + 1]

    /** Builds the line index once the mushaf is loaded. */
    private fun index(): Boolean {
        if (lineBefore != null) return true
        if (!Mushaf.loaded) return false
        val before = IntArray(Mushaf.PAGE_COUNT + 2)
        val first = IntArray(115) { Int.MAX_VALUE }
        val last = IntArray(115) { -1 }
        var n = 0
        for (p in 1..Mushaf.PAGE_COUNT) {
            before[p] = n
            for (row in Mushaf.page(p).rows) if (row.type == 'W') {
                n++
                if (row.surah in 1..114) {
                    if (n < first[row.surah]) first[row.surah] = n
                    last[row.surah] = n
                }
            }
        }
        before[Mushaf.PAGE_COUNT + 1] = n
        surahFirst = first; surahLast = last; lineBefore = before
        return true
    }
}
