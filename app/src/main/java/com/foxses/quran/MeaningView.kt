package com.foxses.quran

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs

/**
 * The same page read ayah by ayah: Arabic in the mushaf face, the meaning under
 * it. Swipe sideways like the mushaf to turn the page; long-press an ayah to put
 * the reading mark on it; tap to show or hide the bars.
 */
class MeaningView(
    context: Context,
    private val onTurn: (next: Boolean) -> Unit,
    private val onMark: (page: Int, line: Int) -> Unit,
    /** Tap: show or hide the reader's bars. */
    private val onTap: () -> Unit,
) : ScrollView(context) {

    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val flingSpeed = Theme.dp(context, 700f)
    private var page = 1

    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
            if (abs(vx) > flingSpeed && abs(vx) > abs(vy) * 2) {
                onTurn(vx > 0) // finger moving right = next page, as in the mushaf
                return true
            }
            return false
        }
    })

    init {
        setBackgroundColor(Theme.PAPER)
        isVerticalScrollBarEnabled = false
        addView(list)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        gestures.onTouchEvent(ev)
        return super.dispatchTouchEvent(ev)
    }

    /** Letter size step (TextSize), read on every show. */
    private var step = TextSize.DEFAULT
    /** Size of surah titles and the bismillah, set by show / showFlow. */
    private var titleSp = 24f
    /** Pronunciation under the Arabic; never in the Arabic-only flowing text. */
    private var pronounce = false

    fun show(number: Int, mode: Mode, mark: Mark?) {
        step = TextSize.get(context)
        titleSp = TextSize.arabicSp(step) * 0.9f
        pronounce = Pronunciation.shown(context)
        val samePage = number == page && list.childCount > 0
        page = number
        list.removeAllViews()
        list.setPadding(0, dp(64), 0, dp(148)) // clear of the bars
        val surahs = Mushaf.surahs(context)
        val verses = Meaning.onPage(number)
        val markedIndex = mark?.takeIf { it.page == number }?.let { m ->
            verses.indexOfLast { it.startPage < number || (it.startPage == number && it.startLine <= m.line) }
        } ?: -1

        for ((i, v) in verses.withIndex()) {
            if (v.ayah == 1 && v.startPage == number) list.addView(surahTitle(surahs[v.surah - 1]))
            list.addView(ayahBlock(v, mode, i == markedIndex, continued = v.startPage < number))
        }
        list.addView(TextView(context).apply {
            text = Meaning.source(mode) + if (pronounce) "\n" + Pronunciation.note() else ""
            setLineSpacing(0f, 1.25f)
            textSize = 12f
            setTextColor(Theme.MUTED)
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(16), dp(16), dp(8))
        })
        if (!samePage) scrollTo(0, 0) // re-marking the same page keeps the reader's place
    }

    /**
     * "শুধু আরবি" in large letters: the text of the page flowing like a book, one
     * justified paragraph per surah, ayah circles inline. Long-press an ayah to mark it.
     */
    fun showFlow(number: Int, sizeSp: Float, mark: Mark?) {
        val samePage = number == page && list.childCount > 0
        page = number
        titleSp = sizeSp * 0.8f
        pronounce = false
        list.removeAllViews()
        list.setPadding(0, dp(64), 0, dp(96)) // clear of the bars
        val surahs = Mushaf.surahs(context)
        val verses = Meaning.onPage(number)
        val markedIndex = mark?.takeIf { it.page == number }?.let { m ->
            verses.indexOfLast { it.startPage < number || (it.startPage == number && it.startLine <= m.line) }
        } ?: -1

        var i = 0
        while (i < verses.size) {
            val first = verses[i]
            if (first.ayah == 1 && first.startPage == number) list.addView(surahTitle(surahs[first.surah - 1]))
            val text = SpannableStringBuilder()
            val group = ArrayList<Verse>()
            val starts = ArrayList<Int>()
            while (i < verses.size && verses[i].surah == first.surah) {
                val v = verses[i]
                if (text.isNotEmpty()) text.append(' ')
                starts.add(text.length)
                group.add(v)
                val from = text.length
                text.append(v.arabic)
                if (i == markedIndex) text.setSpan(BackgroundColorSpan(Theme.MARK_TEXT_TINT), from, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                i++
            }
            list.addView(paragraph(text, group, starts, sizeSp))
        }
        if (!samePage) scrollTo(0, 0)
    }

    private fun paragraph(text: CharSequence, group: List<Verse>, starts: List<Int>, sizeSp: Float): View {
        var downX = 0f
        var downY = 0f
        return TextView(context).apply {
            this.text = text
            typeface = Theme.quran(context)
            textSize = sizeSp
            setTextColor(Theme.INK)
            textDirection = View.TEXT_DIRECTION_RTL
            gravity = Gravity.RIGHT // absolute: END on an RTL paragraph means left
            justificationMode = Layout.JUSTIFICATION_MODE_INTER_WORD
            setLineSpacing(0f, 1.3f)
            setPadding(dp(18), dp(8), dp(18), dp(16))
            setOnTouchListener { _, e ->
                if (e.actionMasked == MotionEvent.ACTION_DOWN) { downX = e.x; downY = e.y }
                false
            }
            setOnClickListener { onTap() }
            setOnLongClickListener {
                val at = getOffsetForPosition(downX, downY)
                val v = group[starts.indexOfLast { it <= at }.coerceAtLeast(0)]
                onMark(page, if (v.startPage == page) v.startLine else Mushaf.page(page).nearestTextLine(1))
                true
            }
        }
    }

    private fun surahTitle(s: Surah): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(dp(16), dp(20), dp(16), dp(8))
        addView(TextView(context).apply {
            text = "سورة ${s.arabic}"
            typeface = Theme.quran(context)
            textSize = titleSp
            setTextColor(Theme.INK)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(6), dp(24), dp(10))
            background = TitleBand()
        })
        addView(TextView(context).apply {
            text = "${Lang.name(s)} · ${Lang.meaning(s)} · ${Lang.t("আয়াত", "Ayahs")} ${Lang.num(s.verses)}"
            textSize = 13f
            setTextColor(Theme.MUTED)
            setPadding(0, dp(6), 0, 0)
        })
        if (s.id != 1 && s.id != 9) addView(TextView(context).apply {
            text = Mushaf.bismillah.joinToString(" ")
            typeface = Theme.quran(context)
            textSize = titleSp
            setTextColor(Theme.INK)
            setPadding(0, dp(10), 0, 0)
        })
        // The bismillah is al-Fatihah's first ayah.
        if (s.id != 1 && s.id != 9 && pronounce) Pronunciation.of(0)?.let { addView(pronunciation(it).apply { gravity = Gravity.CENTER }) }
    }

    private fun pronunciation(line: CharSequence) = TextView(context).apply {
        text = line
        textSize = TextSize.translationSp(step)
        setTextColor(Theme.FRAME_LINE)
        textDirection = View.TEXT_DIRECTION_LTR
        setLineSpacing(0f, 1.3f)
        setPadding(0, 0, 0, dp(8))
    }

    private fun ayahBlock(v: Verse, mode: Mode, marked: Boolean, continued: Boolean): View =
        object : LinearLayout(context) {
            private val rule = Paint().apply { color = Theme.RULE; strokeWidth = 1f }
            private val ribbon = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Theme.MARK }

            init {
                orientation = VERTICAL
                setPadding(dp(20), dp(14), dp(20), dp(16))
                setWillNotDraw(false)
                if (marked) setBackgroundColor(Theme.MARK_TINT)
                isLongClickable = true
                setOnClickListener { onTap() }
                setOnLongClickListener {
                    val line = if (v.startPage == page) v.startLine else Mushaf.page(page).nearestTextLine(1)
                    onMark(page, line)
                    true
                }
                contentDescription = Lang.t("সূরা ${v.surah}, আয়াত ${v.ayah}", "Surah ${v.surah}, ayah ${v.ayah}")

                addView(TextView(context).apply {
                    text = "${Lang.num(v.surah)}:${Lang.num(v.ayah)}" + if (continued) Lang.t("  · আগের পৃষ্ঠা থেকে", "  · from the previous page") else ""
                    textSize = 12f
                    setTextColor(Theme.FRAME_LINE)
                })
                addView(TextView(context).apply {
                    text = v.arabic
                    typeface = Theme.quran(context)
                    textSize = TextSize.arabicSp(step)
                    setTextColor(Theme.INK)
                    textDirection = View.TEXT_DIRECTION_RTL
                    gravity = Gravity.RIGHT
                    setLineSpacing(0f, 1.25f)
                    setPadding(0, dp(4), 0, dp(8))
                })
                if (pronounce) Pronunciation.of(v.index)?.let { addView(pronunciation(it)) }
                addView(TextView(context).apply {
                    text = Meaning.translation(mode, v)
                    textSize = TextSize.translationSp(step)
                    setTextColor(Theme.INK)
                    setLineSpacing(0f, 1.3f)
                    if (mode == Mode.ENGLISH) typeface = Typeface.SERIF
                })
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                canvas.drawLine(dp(20).toFloat(), height - 1f, width - dp(20).toFloat(), height - 1f, rule)
                if (marked) canvas.drawRect(0f, 0f, dp(5).toFloat(), height.toFloat(), ribbon)
            }
        }

    /** Light blue band with the mushaf's double rule, for surah titles. */
    private inner class TitleBand : android.graphics.drawable.Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Theme.FRAME_LINE }
        private val f = Paint().apply { color = Theme.FRAME_FILL }

        override fun draw(canvas: Canvas) {
            val b = bounds
            canvas.drawRect(b, f)
            p.strokeWidth = Theme.dp(context, 1.2f)
            canvas.drawRect(b.left + 1f, b.top + 1f, b.right - 1f, b.bottom - 1f, p)
            val g = Theme.dp(context, 3f)
            p.strokeWidth = Theme.dp(context, 0.5f)
            canvas.drawRect(b.left + g, b.top + g, b.right - g, b.bottom - g, p)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = android.graphics.PixelFormat.OPAQUE
    }

    private fun dp(v: Int) = Theme.dp(context, v)
}
