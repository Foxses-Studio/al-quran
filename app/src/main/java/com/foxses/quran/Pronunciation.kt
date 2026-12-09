package com.foxses.quran

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.UnderlineSpan

/**
 * How each ayah sounds, in English letters (assets/translit_en.txt, from Tanzil.net),
 * for readers who cannot read Arabic yet. Off until the reader turns it on; shown only
 * in the meaning view, never on the mushaf page. In the file [x] is underlined (a long
 * vowel or a heavy letter) and {x} underlined italic.
 */
object Pronunciation {
    private const val PREFS = "reader"
    @Volatile private var lines: Array<String>? = null

    fun shown(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("translit", false)

    fun setShown(context: Context, on: Boolean) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("translit", on).apply()

    /** Reads the text if it is turned on. Off the main thread. */
    fun load(context: Context) {
        if (!shown(context)) return
        synchronized(this) {
            if (lines == null) lines = context.assets.open("translit_en.txt").bufferedReader(Charsets.UTF_8)
                .useLines { it.toList() }.toTypedArray()
        }
    }

    /** The ayah at [index] (0 = al-Fatihah 1), or null when it is not loaded. */
    fun of(index: Int): CharSequence? {
        val raw = lines?.getOrNull(index) ?: return null
        val out = SpannableStringBuilder()
        var from = 0
        for (c in raw) when (c) {
            '[', '{' -> from = out.length
            ']', '}' -> {
                out.setSpan(UnderlineSpan(), from, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (c == '}') out.setSpan(StyleSpan(Typeface.ITALIC), from, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            else -> out.append(c)
        }
        return out
    }

    /** Source, how to read the marks, and the advice to learn from a teacher. */
    fun note(): String = Lang.t(
        "উচ্চারণ: Tanzil.net · দাগ দেওয়া a = লম্বা টান, দাগ দেওয়া অন্য অক্ষর = আরবির আলাদা উচ্চারণ, ʿ = আইন, ʾ = হামযা\nউচ্চারণ শুধু সাহায্যের জন্য। সঠিকভাবে পড়তে ওস্তাদের কাছে আরবি শিখুন।",
        "Pronunciation: Tanzil.net · underlined a = long vowel, other underlined letters = distinct Arabic sounds, ʿ = ayn, ʾ = hamza\nIt is only an aid. To recite correctly, learn the Arabic with a teacher.")
}
