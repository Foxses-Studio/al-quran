package com.foxses.quran

import android.content.Context
import android.graphics.Typeface

/**
 * Colours and small helpers. Cream paper from the printed mushaf; the frame, rules and
 * buttons in the logo's deep green and gold (2.3, docs/design.md).
 */
object Theme {
    const val PAPER = 0xFFFBF7EC.toInt()
    const val INK = 0xFF141414.toInt()
    const val FRAME_LINE = 0xFF0F5C34.toInt()   // logo green: rules, buttons, accents
    const val FRAME_FILL = 0xFFEDE0B8.toInt()   // pale gold: the frame band, title bands
    const val FRAME_MOTIF = 0xFFB8963E.toInt()  // logo gold: lozenges along the band
    const val RULE = 0x558C7A4A
    const val MARK = 0xFFB0302A.toInt()
    const val MARK_TINT = 0x1F0F5C34          // the marked line or ayah: a light green wash
    const val MARK_TEXT_TINT = 0x2E0F5C34     // the marked ayah inside flowing text
    const val PRESS = 0x260F5C34              // touch feedback: green, never the system yellow
    const val MUTED = 0xFF6B6455.toInt()

    /** Touch feedback for anything tappable: a soft green ripple inside the view's bounds. */
    fun press(context: Context): android.graphics.drawable.Drawable = android.graphics.drawable.RippleDrawable(
        android.content.res.ColorStateList.valueOf(PRESS), null, android.graphics.drawable.ColorDrawable(0xFFFFFFFF.toInt()))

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
