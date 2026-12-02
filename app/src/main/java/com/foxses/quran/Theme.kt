package com.foxses.quran

import android.content.Context
import android.graphics.Typeface

/** Colours and small helpers. Every colour comes from the printed mushaf (docs/design.md). */
object Theme {
    const val PAPER = 0xFFFBF7EC.toInt()
    const val INK = 0xFF141414.toInt()
    const val FRAME_LINE = 0xFF3E7FA6.toInt()
    const val FRAME_FILL = 0xFFBFDDEB.toInt()
    const val FRAME_MOTIF = 0xFF7FB5CF.toInt()
    const val RULE = 0x55557A8C
    const val MARK = 0xFFB0302A.toInt()
    const val MARK_TINT = 0x22E0A800
    const val MUTED = 0xFF6B6455.toInt()

    private var quranFace: Typeface? = null

    /** The IndoPak Nastaleeq face used for every Arabic glyph in the app. */
    fun quran(context: Context): Typeface =
        quranFace ?: Typeface.createFromAsset(context.applicationContext.assets, "fonts/indopak.ttf").also { quranFace = it }

    private const val URDU = "۰۱۲۳۴۵۶۷۸۹"
    private const val BANGLA = "০১২৩৪৫৬৭৮৯"

    /** 234 → ۲۳۴, as printed in the mushaf. */
    fun urdu(n: Int): String = n.toString().map { URDU[it - '0'] }.joinToString("")

    /** 234 → ২৩৪, for the Bangla parts of the UI. */
    fun bangla(n: Int): String = n.toString().map { BANGLA[it - '0'] }.joinToString("")

    fun dp(context: Context, v: Float): Float = v * context.resources.displayMetrics.density
    fun dp(context: Context, v: Int): Int = (v * context.resources.displayMetrics.density + 0.5f).toInt()
}
