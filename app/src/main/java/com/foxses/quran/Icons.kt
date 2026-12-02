package com.foxses.quran

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.view.View

/** The app's drawn icons: back arrow, bookmark ribbon, search, close. No icon library. */
class IconView(context: Context, private val kind: Kind, private val tint: Int) : View(context) {
    enum class Kind { BACK, RIBBON, SEARCH, CLOSE, GLOBE }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = tint
        strokeWidth = Theme.dp(context, 2f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        path.reset()
        when (kind) {
            Kind.BACK -> {
                paint.style = Paint.Style.STROKE
                path.moveTo(w * 0.62f, h * 0.28f)
                path.lineTo(w * 0.38f, h * 0.5f)
                path.lineTo(w * 0.62f, h * 0.72f)
            }
            Kind.RIBBON -> {
                paint.style = Paint.Style.FILL
                path.moveTo(w * 0.34f, h * 0.2f)
                path.lineTo(w * 0.66f, h * 0.2f)
                path.lineTo(w * 0.66f, h * 0.8f)
                path.lineTo(w * 0.5f, h * 0.66f)
                path.lineTo(w * 0.34f, h * 0.8f)
                path.close()
            }
            Kind.SEARCH -> {
                // A lens and handle, sized to the view's shorter side so it stays round.
                paint.style = Paint.Style.STROKE
                val s = minOf(w, h)
                val cx = w / 2 - s * 0.06f
                val cy = h / 2 - s * 0.06f
                path.addCircle(cx, cy, s * 0.16f, Path.Direction.CW)
                path.moveTo(cx + s * 0.115f, cy + s * 0.115f)
                path.lineTo(cx + s * 0.27f, cy + s * 0.27f)
            }
            Kind.GLOBE -> {
                // Language: a globe with its equator and one meridian.
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = Theme.dp(context, 1.5f)
                val s = minOf(w, h)
                val r = s * 0.38f
                path.addCircle(w / 2, h / 2, r, Path.Direction.CW)
                path.addOval(w / 2 - r * 0.45f, h / 2 - r, w / 2 + r * 0.45f, h / 2 + r, Path.Direction.CW)
                path.moveTo(w / 2 - r, h / 2); path.lineTo(w / 2 + r, h / 2)
            }
            Kind.CLOSE -> {
                paint.style = Paint.Style.STROKE
                val s = minOf(w, h) * 0.17f
                path.moveTo(w / 2 - s, h / 2 - s); path.lineTo(w / 2 + s, h / 2 + s)
                path.moveTo(w / 2 + s, h / 2 - s); path.lineTo(w / 2 - s, h / 2 + s)
            }
        }
        canvas.drawPath(path, paint)
    }
}
