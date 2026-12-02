package com.foxses.quran

import android.content.Context

/**
 * The app's own language, chosen on first launch (বাংলা or English) and changeable
 * from the surah list. The Quran text is always Arabic; this is everything around it.
 */
object Lang {
    private const val PREFS = "app"

    /** True for English, false for Bangla. Read once per screen in onCreate via [load]. */
    var en = false
        private set

    /** Whether the reader has picked a language yet (false on first launch). */
    fun chosen(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains("lang")

    fun load(context: Context) {
        en = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("lang", "bn") == "en"
    }

    fun set(context: Context, english: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("lang", if (english) "en" else "bn").apply()
        en = english
    }

    /** The Bangla or English form of a piece of UI text. */
    fun t(bn: String, en: String): String = if (this.en) en else bn

    /** A number in Bangla or Western digits. */
    fun num(n: Int): String = if (en) n.toString() else Theme.bangla(n)

    /** A surah's name and the meaning of the name, in the app's language. */
    fun name(s: Surah): String = if (en) s.simple else s.bangla
    fun meaning(s: Surah): String = if (en) s.meaningEn else s.meaning
}
