package com.foxses.quran

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

/**
 * One surah: the number in a lozenge (the motif of the mushaf's border), the name
 * with its meaning and ayah count, and on the right the Arabic name with the page
 * and Makki/Madani. Every line stays one line. A ruled line underneath.
 * With [khatam], the row also shows how much of the surah the running khatam has
 * read: the ruled line fills in green from the right, and a finished surah's
 * lozenge turns green.
 */
class SurahRow(context: Context, private val khatam: Boolean) : LinearLayout(context) {
    private val lozenge = Lozenge(context)
    private val number = TextView(context).apply {
        textSize = 12f
        setTextColor(Theme.FRAME_LINE)
        gravity = Gravity.CENTER
        background = lozenge
    }
    private val name = oneLine(16f, Theme.INK).apply { setTypeface(typeface, Typeface.BOLD) }
    private val facts = oneLine(13f, Theme.MUTED)
    private val arabic = TextView(context).apply {
        typeface = Theme.quran(context)
        textSize = 23f
        setTextColor(Theme.INK)
        gravity = Gravity.RIGHT
        maxLines = 1
    }
    private val where = oneLine(12f, Theme.MUTED).apply { gravity = Gravity.END }
    private val rule = Paint().apply { color = Theme.RULE; strokeWidth = 1f }
    private val readRule = Paint().apply { color = Theme.FRAME_LINE }
    /** Share of this surah read in the khatam, 0–100. */
    private var pct = 0

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(72)
        setPadding(dp(16), dp(10), dp(20), dp(10))
        setWillNotDraw(false)
        addView(number, LayoutParams(dp(44), dp(44)))
        addView(LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(14), 0, dp(10), 0)
            addView(name)
            addView(facts)
        }, LayoutParams(0, -2, 1f))
        addView(LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.END
            addView(arabic, LayoutParams(-2, -2).apply { gravity = Gravity.END })
            addView(where, LayoutParams(-2, -2).apply { gravity = Gravity.END })
        }, LayoutParams(-2, -2))
    }

    private fun oneLine(sp: Float, color: Int) = TextView(context).apply {
        textSize = sp
        setTextColor(color)
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }

    fun bind(s: Surah) {
        number.text = Lang.num(s.id)
        name.text = Lang.name(s)
        facts.text = "${Lang.meaning(s)} · ${Lang.num(s.verses)} ${Lang.t("আয়াত", "ayahs")}"
        arabic.text = s.arabic
        pct = if (khatam) Khatam.surahPercent(context, s.id) ?: 0 else 0
        lozenge.done = pct == 100
        number.setTextColor(if (pct == 100) Theme.PAPER else Theme.FRAME_LINE)
        number.invalidate()
        val state = when (pct) { 0 -> ""; 100 -> Lang.t("✓ পড়া শেষ · ", "✓ Read · "); else -> "${Lang.num(pct)}% · " }
        where.text = state + "${Lang.t("পৃ.", "p.")} ${Lang.num(s.startPage)} · ${if (s.makki) Lang.t("মক্কী", "Makki") else Lang.t("মাদানী", "Madani")}"
        contentDescription = Lang.t("সূরা ${s.id}, ${s.bangla}, পৃষ্ঠা ${s.startPage}", "Surah ${s.id}, ${s.simple}, page ${s.startPage}") +
            if (pct > 0) Lang.t(", খতমে $pct% পড়া", ", $pct% read in the khatam") else ""
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val left = dp(16).toFloat(); val right = width - dp(20).toFloat()
        canvas.drawLine(left, height - 1f, right, height - 1f, rule)
        // The read part of the surah, from the right like the page turns.
        if (pct > 0) canvas.drawRect(right - (right - left) * pct / 100f, height - Theme.dp(context, 2.5f), right, height.toFloat(), readRule)
    }

    private fun dp(v: Int) = Theme.dp(context, v)
}

/** A lozenge in the frame's colours: gold band, paper centre (green when [done]), two fine rules. */
class Lozenge(private val context: Context) : android.graphics.drawable.Drawable() {
    var done = false
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Theme.FRAME_LINE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = android.graphics.Path()

    private fun diamond(cx: Float, cy: Float, r: Float) {
        path.reset()
        path.moveTo(cx, cy - r); path.lineTo(cx + r, cy); path.lineTo(cx, cy + r); path.lineTo(cx - r, cy); path.close()
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val r = minOf(b.width(), b.height()) / 2f - 1f
        diamond(cx, cy, r)
        fill.color = Theme.FRAME_FILL
        canvas.drawPath(path, fill)
        stroke.strokeWidth = Theme.dp(context, 1.2f)
        canvas.drawPath(path, stroke)
        diamond(cx, cy, r * 0.78f)
        fill.color = if (done) Theme.FRAME_LINE else Theme.PAPER
        canvas.drawPath(path, fill)
        stroke.strokeWidth = Theme.dp(context, 0.6f)
        canvas.drawPath(path, stroke)
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
}

/** The mushaf's double rule, used for boxed buttons and cards. */
class FrameDrawable(private val context: Context, private val thin: Boolean = false) : android.graphics.drawable.Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Theme.FRAME_LINE }
    private val f = Paint().apply { color = if (thin) Theme.PAPER else Theme.FRAME_FILL }
    private val inner = Paint().apply { color = Theme.PAPER }

    override fun draw(canvas: Canvas) {
        val b = bounds
        canvas.drawRect(b, f)
        val band = if (thin) 0f else Theme.dp(context, 6f)
        if (band > 0) canvas.drawRect(b.left + band, b.top + band, b.right - band, b.bottom - band, inner)
        p.strokeWidth = Theme.dp(context, if (thin) 1f else 1.4f)
        canvas.drawRect(b.left + 1f, b.top + 1f, b.right - 1f, b.bottom - 1f, p)
        val gap = Theme.dp(context, if (thin) 3f else 6f)
        p.strokeWidth = Theme.dp(context, 0.7f)
        canvas.drawRect(b.left + gap, b.top + gap, b.right - gap, b.bottom - gap, p)
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = android.graphics.PixelFormat.OPAQUE
}

/** A bar like the mushaf border: gold band with a green rule, the read part green, filling from the right. */
class ProgressBand(context: Context, private val fraction: Float, private val started: Boolean) : View(context) {
    private val fill = Paint().apply { color = Theme.FRAME_FILL }
    private val done = Paint().apply { color = Theme.FRAME_LINE }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Theme.FRAME_LINE }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        canvas.drawRect(0f, 0f, w, h, fill)
        if (started) {
            // Even the first lines show: never thinner than the bar is tall.
            val read = maxOf(w * fraction.coerceIn(0f, 1f), h)
            canvas.drawRect(w - read, 0f, w, h, done)
        }
        line.strokeWidth = Theme.dp(context, 1f)
        canvas.drawRect(0.5f, 0.5f, w - 0.5f, h - 0.5f, line)
    }
}
