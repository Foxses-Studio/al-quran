package com.foxses.quran

import android.content.Context

/** The one reading mark: a page and the line on it where the reader stopped. */
data class Mark(val page: Int, val line: Int)

object Bookmark {
    private const val PREFS = "bookmark"

    fun get(context: Context): Mark? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val page = p.getInt("page", 0)
        if (page !in 1..Mushaf.PAGE_COUNT) return null
        return Mark(page, p.getInt("line", 1).coerceIn(1, Mushaf.LINES))
    }

    fun set(context: Context, mark: Mark) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("page", mark.page)
            .putInt("line", mark.line)
            .apply()
    }
}
