package com.foxses.quran

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.min

/**
 * Draws one mushaf page the way the Taj-style IndoPak print does: cream paper,
 * a blue frame with a patterned band, sixteen ruled lines, every full line
 * justified edge to edge. Nothing is reflowed — each printed line stays a line.
 */
class PageView(context: Context) : View(context) {
    var page: Page? = null
        set(value) {
            if (value !== field) offsetY = 0f // a new page starts at its top
            field = value
            invalidate()
        }

    /** Line to show the reading mark on, or 0 for none. */
    var markedLine = 0
        set(value) { field = value; invalidate() }

    private val face = Theme.quran(context)
    // Fill only. An outline stroke (tried in 1.0 for a heavier look) closes the
    // small hollow signs — the ruku "ع" box, its fraction, small zeros — into black blobs.
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = face
        color = Theme.INK
        style = Paint.Style.FILL
    }

    private fun ink(size: Float) {
        text.textSize = size
    }

    /**
     * Draws one word as a right-to-left run with its left edge at [x]. drawText
     * would apply left-to-right paragraph rules, which moves a waqf sign that
     * follows a space (e.g. "اِبْلِیْسَ ؕ") to the wrong end of the word.
     */
    private fun word(canvas: Canvas, s: String, x: Float, y: Float) =
        canvas.drawTextRun(s, 0, s.length, 0, s.length, x, y, true, text)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()
    private val frame = RectF()
    private val inner = RectF()
    private val box = RectF()

    // Geometry, computed in onSizeChanged.
    private var textLeft = 0f
    private var textRight = 0f
    private var textTop = 0f
    /** A sixteenth of the text area: the line height on every ordinary page. */
    private var baseLineH = 0f
    private var band = 0f
    private var headerH = 0f

    // Layout of the page being drawn (see layoutFor). Ordinary pages: sixteen lines from
    // the top. The two opening pages have only seven or eight lines, so — as in the
    // print — they stand as a larger block in the middle of the page.
    private var lineH = 0f
    private var blockTop = 0f
    private var blockFirst = 1
    private var opening = false

    /**
     * Height of the drawn page. Portrait: the screen. Landscape: the print's
     * proportions at the full screen width — letters about twice as large — and
     * the reader scrolls it up and down.
     */
    private var contentH = 0f
    private var offsetY = 0f

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        contentH = if (w > h) w * 1.55f else h.toFloat()
        offsetY = offsetY.coerceIn(0f, maxOffset())
        // Thin margins: every pixel of width goes to the letters (1.5).
        val pad = Theme.dp(context, 3f)
        headerH = min(w * 0.065f, Theme.dp(context, 34f))
        band = min(w * 0.02f, Theme.dp(context, 12f))
        frame.set(pad, pad + headerH, w - pad, contentH - pad)
        inner.set(frame.left + band, frame.top + band, frame.right - band, frame.bottom - band)
        // Room for ayah circles and waqf signs, whose ink reaches past a word's measured
        // width (at 1.4% the circle at a line's left end ran into the frame).
        val side = w * 0.025f
        textLeft = inner.left + side
        textRight = inner.right - side
        textTop = inner.top
        baseLineH = inner.height() / Mushaf.LINES
        page?.let { layoutFor(it) }
    }

    private fun layoutFor(p: Page) {
        opening = p.number <= 2
        if (!opening) {
            lineH = baseLineH; blockTop = textTop; blockFirst = 1
            return
        }
        val first = p.rows.minOf { it.line }
        val count = p.rows.maxOf { it.line } - first + 1
        lineH = min(inner.height() * 0.9f / count, baseLineH * 2.4f)
        blockTop = textTop + (inner.height() - count * lineH) / 2
        blockFirst = first
    }

    private fun maxOffset() = (contentH - height).coerceAtLeast(0f)

    /** Scrolls a landscape page by [dy]; false when already at that end. */
    fun scrollContent(dy: Float): Boolean {
        val next = (offsetY + dy).coerceIn(0f, maxOffset())
        if (next == offsetY) return false
        offsetY = next
        invalidate()
        return true
    }

    /** Line under a y position on screen (for long-press), 1..16. */
    fun lineAt(y: Float): Int {
        page?.let { layoutFor(it) }
        return (((y + offsetY - blockTop) / lineH).toInt() + blockFirst).coerceIn(1, Mushaf.LINES)
    }

    private fun lineTop(line: Int) = blockTop + (line - blockFirst) * lineH

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(Theme.PAPER)
        val p = page ?: return
        layoutFor(p)
        canvas.save()
        canvas.translate(0f, -offsetY)
        drawFrame(canvas)
        drawHeader(canvas, p)

        val avail = textRight - textLeft
        val firstLine = p.rows.minOf { it.line }
        val lastLine = p.rows.maxOf { it.line }
        // One text size per screen: fits half the lines, the rest are gently narrowed.
        // Opening pages: as large as their longest line allows, each line centred.
        val widest = p.rows.filter { it.type == 'W' }.maxOfOrNull { it.natural } ?: Mushaf.typicalLine
        val size = if (opening) min(lineH * 0.5f, avail * 0.9f / widest * Mushaf.MEASURE_SIZE)
            else min(lineH * 0.62f, avail / Mushaf.typicalLine * Mushaf.MEASURE_SIZE)

        if (markedLine in 1..Mushaf.LINES) {
            val top = lineTop(markedLine)
            fill.color = Theme.MARK_TINT
            canvas.drawRect(inner.left, top, inner.right, top + lineH, fill)
        }

        // Ruled lines between text lines, as in the print (on the opening pages only around the text).
        stroke.color = Theme.RULE
        stroke.strokeWidth = 1f
        val (ruleFrom, ruleTo) = if (opening) firstLine - 1 to lastLine else 1 to Mushaf.LINES - 1
        for (i in ruleFrom..ruleTo) {
            val y = lineTop(i + 1)
            canvas.drawLine(inner.left, y, inner.right, y, stroke)
        }

        for ((index, row) in p.rows.withIndex()) {
            val top = lineTop(row.line)
            when (row.type) {
                'W' -> {
                    // The last line of a surah is centred, not stretched. The next surah's
                    // title may be on the next page (e.g. al-Ikhlas ends page 547).
                    val next = p.rows.getOrNull(index + 1)
                        ?: if (p.number < Mushaf.PAGE_COUNT) Mushaf.page(p.number + 1).rows.firstOrNull { it.type != 'E' } else null
                    val endsSurah = next == null || next.type == 'S' || next.type == 'H'
                    // Opening pages: each line centred with natural spacing, not stretched (1.7).
                    if (opening) drawRun(canvas, row.words, row.widths, (textLeft + textRight) / 2, baseline(top), size, centered = true)
                    else drawWords(canvas, row, top, size, avail, endsSurah)
                }
                'S' -> drawTitle(canvas, row.surah, top, size, withBismillah = false)
                'H' -> drawTitle(canvas, row.surah, top, size, withBismillah = true)
                'B' -> drawRun(canvas, Mushaf.bismillah, Mushaf.bismillahWidths, (textLeft + textRight) / 2, baseline(top), size, centered = true)
            }
        }

        if (markedLine in 1..Mushaf.LINES) drawRibbon(canvas, lineTop(markedLine))
        canvas.restore()
    }

    private fun baseline(top: Float) = top + lineH * 0.64f

    private fun drawFrame(canvas: Canvas) {
        fill.color = Theme.FRAME_FILL
        canvas.drawRect(frame, fill)
        fill.color = Theme.PAPER
        canvas.drawRect(inner, fill)

        // Small lozenges running along the band, like the printed border pattern.
        fill.color = Theme.FRAME_MOTIF
        val step = band * 1.1f
        val r = band * 0.24f
        fun lozenge(cx: Float, cy: Float) {
            path.reset()
            path.moveTo(cx, cy - r); path.lineTo(cx + r, cy); path.lineTo(cx, cy + r); path.lineTo(cx - r, cy); path.close()
            canvas.drawPath(path, fill)
        }
        val midTop = frame.top + band / 2
        val midBottom = frame.bottom - band / 2
        val midLeft = frame.left + band / 2
        val midRight = frame.right - band / 2
        var x = frame.left + band
        while (x < frame.right - band) { lozenge(x, midTop); lozenge(x, midBottom); x += step }
        var y = frame.top + band
        while (y < frame.bottom - band) { lozenge(midLeft, y); lozenge(midRight, y); y += step }

        stroke.color = Theme.FRAME_LINE
        stroke.strokeWidth = Theme.dp(context, 1.6f)
        canvas.drawRect(frame, stroke)
        stroke.strokeWidth = Theme.dp(context, 0.9f)
        canvas.drawRect(inner, stroke)
        val gapIn = band * 0.18f
        stroke.strokeWidth = Theme.dp(context, 0.5f)
        canvas.drawRect(frame.left + gapIn, frame.top + gapIn, frame.right - gapIn, frame.bottom - gapIn, stroke)
    }

    private fun drawHeader(canvas: Canvas, p: Page) {
        text.textScaleX = 1f
        ink(headerH * 0.42f)
        text.color = Theme.INK
        val y = frame.top - headerH * 0.28f
        val surah = Mushaf.surahs(context).getOrNull(p.surah - 1)
        // Right: surah, centre: page number, left: para — all in Urdu digits like the print.
        text.textAlign = Paint.Align.RIGHT
        if (surah != null) canvas.drawText("${surah.arabic} ${Theme.urdu(surah.id)}", frame.right - band * 0.2f, y, text)
        text.textAlign = Paint.Align.CENTER
        canvas.drawText(Theme.urdu(p.number), (frame.left + frame.right) / 2, y, text)
        text.textAlign = Paint.Align.LEFT
        canvas.drawText("${Mushaf.paraNames[p.juz - 1]} ${Theme.urdu(p.juz)}", frame.left + band * 0.2f, y, text)
        text.textAlign = Paint.Align.LEFT
    }

    private fun drawWords(canvas: Canvas, row: Row, top: Float, size: Float, width: Float, endsSurah: Boolean) {
        val k = size / Mushaf.MEASURE_SIZE
        val natural = row.natural * k
        val centre = (textLeft + textRight) / 2
        val y = baseline(top)
        if (row.words.size == 1 || (endsSurah && natural < width * 0.9f)) {
            drawRun(canvas, row.words, row.widths, centre, y, size, centered = true)
            return
        }
        // Justify: share the free space between words; if the line is too long, narrow the glyphs.
        val sum = row.widths.sum() * k
        val minGap = Mushaf.GAP * size * 0.7f
        val gaps = row.words.size - 1
        var scaleX = 1f
        var gap = (width - sum) / gaps
        if (gap < minGap) {
            scaleX = (width - minGap * gaps) / sum
            gap = minGap
        }
        ink(size)
        text.textScaleX = scaleX * Mushaf.CONDENSE // widths are already condensed
        text.textAlign = Paint.Align.LEFT
        text.color = Theme.INK
        var x = centre + width / 2
        for (i in row.words.indices) {
            val w = row.widths[i] * k * scaleX
            word(canvas, row.words[i], x - w, y)
            x -= w + gap
        }
        text.textScaleX = 1f
    }

    /** Words right to left with natural gaps, centred on [cx]. */
    private fun drawRun(canvas: Canvas, words: Array<String>, widths: FloatArray, cx: Float, y: Float, size: Float, centered: Boolean) {
        if (words.isEmpty()) return
        val k = size / Mushaf.MEASURE_SIZE
        val gap = Mushaf.GAP * size
        val total = widths.sum() * k + gap * (words.size - 1)
        ink(size)
        text.textScaleX = Mushaf.CONDENSE
        text.textAlign = Paint.Align.LEFT
        text.color = Theme.INK
        var x = if (centered) cx + total / 2 else cx
        for (i in words.indices) {
            val w = widths[i] * k
            word(canvas, words[i], x - w, y)
            x -= w + gap
        }
    }

    /** Surah title in a double-ruled box; with [withBismillah] the bismillah shares the line. */
    private fun drawTitle(canvas: Canvas, surahId: Int, top: Float, size: Float, withBismillah: Boolean) {
        val surah = Mushaf.surahs(context).getOrNull(surahId - 1) ?: return
        val vPad = lineH * 0.12f
        val left = if (withBismillah) textLeft else textLeft + (textRight - textLeft) * 0.16f
        val right = if (withBismillah) textRight else textRight - (textRight - textLeft) * 0.16f
        box.set(left, top + vPad, right, top + lineH - vPad)
        fill.color = Theme.FRAME_FILL
        canvas.drawRect(box, fill)
        stroke.color = Theme.FRAME_LINE
        stroke.strokeWidth = Theme.dp(context, 1.2f)
        canvas.drawRect(box, stroke)
        val i = lineH * 0.07f
        stroke.strokeWidth = Theme.dp(context, 0.5f)
        canvas.drawRect(box.left + i, box.top + i, box.right - i, box.bottom - i, stroke)

        val titleSize = size * 0.78f
        val y = baseline(top) - lineH * 0.02f
        ink(titleSize)
        text.textScaleX = 1f
        text.color = Theme.INK
        val title = "سورة ${surah.arabic}"
        if (!withBismillah) {
            text.textAlign = Paint.Align.CENTER
            canvas.drawText(title, box.centerX(), y, text)
            text.textAlign = Paint.Align.LEFT
            return
        }
        // Title on the right, verse count on the left, bismillah between them.
        val cell = box.width() * 0.24f
        stroke.strokeWidth = Theme.dp(context, 0.8f)
        canvas.drawLine(box.right - cell, box.top, box.right - cell, box.bottom, stroke)
        canvas.drawLine(box.left + cell, box.top, box.left + cell, box.bottom, stroke)
        fill.color = Theme.PAPER
        canvas.drawRect(box.left + cell, box.top + i, box.right - cell, box.bottom - i, fill)
        text.textAlign = Paint.Align.CENTER
        fitText(canvas, title, box.right - cell / 2, y, titleSize, cell * 0.9f)
        fitText(canvas, "اٰیاتها ${Theme.urdu(surah.verses)}", box.left + cell / 2, y, titleSize, cell * 0.9f)
        text.textAlign = Paint.Align.LEFT
        val middle = box.width() - cell * 2
        val bsize = min(size, middle * 0.9f / ((Mushaf.bismillahWidths.sum() + Mushaf.GAP * Mushaf.MEASURE_SIZE * 3) / Mushaf.MEASURE_SIZE))
        drawRun(canvas, Mushaf.bismillah, Mushaf.bismillahWidths, box.centerX(), baseline(top), bsize, centered = true)
    }

    private fun fitText(canvas: Canvas, s: String, cx: Float, y: Float, size: Float, maxW: Float) {
        ink(size)
        val w = text.measureText(s)
        if (w > maxW) ink(size * maxW / w)
        canvas.drawText(s, cx, y, text)
        ink(size)
    }

    /** A red silk ribbon over the left band at the marked line. */
    private fun drawRibbon(canvas: Canvas, top: Float) {
        val w = band * 0.8f
        val x = frame.left + (band - w) / 2
        val y0 = top - lineH * 0.15f
        val y1 = top + lineH * 1.05f
        path.reset()
        path.moveTo(x, y0)
        path.lineTo(x + w, y0)
        path.lineTo(x + w, y1)
        path.lineTo(x + w / 2, y1 - w * 0.6f)
        path.lineTo(x, y1)
        path.close()
        fill.color = Theme.MARK
        canvas.drawPath(path, fill)
    }
}
