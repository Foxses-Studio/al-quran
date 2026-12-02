package com.foxses.quran

import android.animation.ValueAnimator
import android.content.Context
import android.provider.Settings
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * Turns pages like an Arabic book: drag left-to-right to bring the next page in
 * from the left, right-to-left to go back. The page follows the finger.
 */
class PagerView(
    context: Context,
    private val onPageChanged: (Int) -> Unit,
    private val onTap: () -> Unit,
    private val onLongPress: (page: Int, line: Int) -> Unit,
) : FrameLayout(context) {

    var pageNumber = 1
        private set
    private var mark: Mark? = null

    private var current = PageView(context)
    private var other = PageView(context)
    private var otherNumber = 0

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val flingSpeed = Theme.dp(context, 900f)
    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private var scrolling = false
    private var lastY = 0f
    private var animating = false
    private var velocity: VelocityTracker? = null
    private var flinger: ValueAnimator? = null

    /** Lets a landscape page glide on after a quick up/down swipe. */
    private fun fling(vy: Float) {
        if (abs(vy) < Theme.dp(context, 300f)) return
        val page = current
        var last = 0f
        flinger = ValueAnimator.ofFloat(0f, -vy * 0.3f).apply {
            duration = 450
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener {
                val v = it.animatedValue as Float
                if (!page.scrollContent(v - last)) cancel()
                last = v
            }
            start()
        }
    }

    private val gestures = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            if (!dragging && !scrolling && !animating) onTap()
            return true
        }
        override fun onLongPress(e: MotionEvent) {
            if (dragging || scrolling || animating) return
            val page = Mushaf.page(pageNumber)
            onLongPress(pageNumber, page.nearestTextLine(current.lineAt(e.y)))
        }
    })

    init {
        addView(other, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(current, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        other.visibility = INVISIBLE
    }

    fun show(number: Int) {
        pageNumber = number.coerceIn(1, Mushaf.PAGE_COUNT)
        bind(current, pageNumber)
        current.translationX = 0f
        other.visibility = INVISIBLE
        onPageChanged(pageNumber)
    }

    fun setMark(m: Mark?) {
        mark = m
        current.markedLine = m?.takeIf { it.page == pageNumber }?.line ?: 0
        if (otherNumber > 0) other.markedLine = m?.takeIf { it.page == otherNumber }?.line ?: 0
    }

    private fun bind(view: PageView, number: Int) {
        view.page = Mushaf.page(number)
        view.markedLine = mark?.takeIf { it.page == number }?.line ?: 0
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (animating) return true
        gestures.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.x; downY = e.y; lastY = e.y; dragging = false; scrolling = false
                flinger?.cancel()
                velocity?.recycle(); velocity = VelocityTracker.obtain()
                velocity?.addMovement(e)
            }
            MotionEvent.ACTION_MOVE -> {
                velocity?.addMovement(e)
                val dx = e.x - downX
                val dy = e.y - downY
                if (!dragging && !scrolling && abs(dx) > slop && abs(dx) > abs(dy)) {
                    dragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                } else if (!dragging && !scrolling && abs(dy) > slop && abs(dy) > abs(dx)) {
                    scrolling = true // up/down: scrolls a landscape page
                }
                if (dragging) follow(dx)
                if (scrolling) current.scrollContent(lastY - e.y)
                lastY = e.y
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                velocity?.addMovement(e)
                velocity?.computeCurrentVelocity(1000)
                val vx = velocity?.xVelocity ?: 0f
                val vy = velocity?.yVelocity ?: 0f
                velocity?.recycle(); velocity = null
                if (dragging) settle(e.x - downX, vx)
                if (scrolling) fling(vy)
                dragging = false
                scrolling = false
            }
        }
        return true
    }

    /** Positive dx (finger moving right) = next page, coming in from the left. */
    private fun targetFor(dx: Float) = if (dx > 0) pageNumber + 1 else pageNumber - 1

    private fun follow(rawDx: Float) {
        val target = targetFor(rawDx)
        if (target !in 1..Mushaf.PAGE_COUNT) {
            current.translationX = rawDx * 0.2f // resistance at the first and last page
            other.visibility = INVISIBLE
            return
        }
        if (otherNumber != target) { otherNumber = target; bind(other, target) }
        other.visibility = VISIBLE
        current.translationX = rawDx
        other.translationX = if (rawDx > 0) rawDx - width else rawDx + width
    }

    private fun settle(dx: Float, vx: Float) {
        val target = targetFor(dx)
        val commit = target in 1..Mushaf.PAGE_COUNT &&
            (abs(dx) > width * 0.3f || (abs(vx) > flingSpeed && vx * dx > 0))
        val from = current.translationX
        val to = if (!commit) 0f else if (dx > 0) width.toFloat() else -width.toFloat()
        val reduced = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        if (reduced) { finish(commit, target); return }
        animating = true
        ValueAnimator.ofFloat(from, to).apply {
            duration = 220
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                val x = it.animatedValue as Float
                current.translationX = x
                if (other.visibility == VISIBLE) other.translationX = if (dx > 0) x - width else x + width
            }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    animating = false
                    finish(commit, target)
                }
            })
            start()
        }
    }

    private fun finish(commit: Boolean, target: Int) {
        if (commit) {
            val t = current; current = other; other = t
            current.bringToFront()
            pageNumber = target
            onPageChanged(pageNumber)
        }
        current.translationX = 0f
        other.visibility = INVISIBLE
        otherNumber = 0
    }
}
