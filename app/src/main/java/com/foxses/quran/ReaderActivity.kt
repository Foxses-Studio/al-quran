package com.foxses.quran

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * The reader. Two ways to read the same page: the mushaf page (Arabic only), or
 * ayah by ayah with the Bangla or English meaning. Swipe to turn pages, tap for
 * the bars, long-press a line or an ayah to put the reading mark there.
 */
class ReaderActivity : Activity() {
    companion object {
        const val EXTRA_PAGE = "page"
        const val EXTRA_KHATAM = "khatam"
        /** [khatam]: opened from the khatam page, so marks made here move the khatam. */
        fun open(context: Context, page: Int, khatam: Boolean = false) =
            context.startActivity(Intent(context, ReaderActivity::class.java).putExtra(EXTRA_PAGE, page).putExtra(EXTRA_KHATAM, khatam))
    }

    private lateinit var pager: PagerView
    private lateinit var meaning: MeaningView
    private lateinit var topBar: LinearLayout
    private lateinit var bottomBar: LinearLayout
    private lateinit var title: TextView
    private lateinit var pageInfo: TextView
    private lateinit var smaller: TextView
    private lateinit var larger: TextView

    /** অ− / অ+ : one step smaller or larger letters in the meaning view. */
    private fun sizeButton(label: String, delta: Int) = TextView(this).apply {
        text = label
        textSize = 17f
        setTextColor(Theme.FRAME_LINE)
        gravity = Gravity.CENTER
        contentDescription = if (delta > 0) Lang.t("অক্ষর বড়", "Larger letters") else Lang.t("অক্ষর ছোট", "Smaller letters")
        isClickable = true
        background = Theme.press(context)
        setOnClickListener {
            if (!ready) return@setOnClickListener
            val me = this@ReaderActivity
            if (mode == Mode.ARABIC) ArabicSize.set(me, ArabicSize.get(me) + delta)
            else TextSize.set(me, TextSize.get(me) + delta)
            applyMode()
        }
    }

    /** "শুধু আরবি" past its first size step: the page's text in large flowing letters. */
    private fun largeArabic() = mode == Mode.ARABIC && ArabicSize.get(this) > 0

    /** Fills the ayah view for the current mode and size. */
    private fun showText(n: Int, mark: Mark?) {
        if (largeArabic()) meaning.showFlow(n, ArabicSize.sp(ArabicSize.get(this)), mark)
        else meaning.show(n, mode, mark)
    }
    private val modeTabs = HashMap<Mode, TextView>()
    private lateinit var pronounceSwitch: android.widget.Switch
    private var mode = Mode.ARABIC
    private var currentPage = 1
    private var barsShown = true
    private var ready = false
    /** Reading the running khatam (opened from the khatam page). */
    private val khatamSession: Boolean get() = intent.getBooleanExtra(EXTRA_KHATAM, false) && Khatam.active(this)

    /** The mark this reader shows and moves: the khatam's, or the everyday one. */
    private fun shownMark(): Mark? = if (khatamSession) Khatam.mark(this) else Bookmark.get(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        currentPage = savedInstanceState?.getInt(EXTRA_PAGE) ?: intent.getIntExtra(EXTRA_PAGE, 1)
        Lang.load(this)
        mode = Mode.get(this)

        pager = PagerView(this,
            onPageChanged = { n ->
                val turned = n != currentPage
                currentPage = n
                updateBars()
                if (turned) showBars(false)
            },
            onTap = { showBars(!barsShown) },
            onLongPress = { page, line -> putMark(page, line) },
        )
        meaning = MeaningView(this,
            onTurn = { next -> turnMeaning(next) },
            onMark = { page, line -> putMark(page, line) },
            onTap = { showBars(!barsShown) },
        )

        val root = FrameLayout(this).apply { setBackgroundColor(Theme.PAPER) }
        root.addView(pager, FrameLayout.LayoutParams(-1, -1))
        root.addView(meaning, FrameLayout.LayoutParams(-1, -1))
        topBar = buildTopBar()
        root.addView(topBar, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
        bottomBar = buildBottomBar()
        root.addView(bottomBar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        setContentView(root)
        Edge.apply(this, root)
        pager.visibility = View.INVISIBLE
        meaning.visibility = View.INVISIBLE

        // The text is parsed once per process; on a cold start this takes a moment.
        Thread {
            Mushaf.load(this)
            Meaning.load(this, mode)
            Pronunciation.load(this)
            runOnUiThread {
                if (isFinishing) return@runOnUiThread
                ready = true
                applyMode()
            }
        }.start()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(EXTRA_PAGE, currentPage)
    }

    private fun applyMode() {
        for ((m, tab) in modeTabs) styleTab(tab, m == mode)
        pronounceSwitch.visibility = if (mode == Mode.ARABIC) View.GONE else View.VISIBLE
        val mark = shownMark()
        if (mode == Mode.ARABIC && !largeArabic()) {
            meaning.visibility = View.INVISIBLE
            pager.visibility = View.VISIBLE
            pager.setMark(mark)
            pager.show(currentPage)
        } else {
            pager.visibility = View.INVISIBLE
            meaning.visibility = View.VISIBLE
            showText(currentPage, mark)
        }
        updateBars()
    }

    private fun switchMode(m: Mode) {
        if (m == mode || !ready) return
        mode = m
        Mode.set(this, m)
        Thread {
            Meaning.load(this, m)
            runOnUiThread { if (!isFinishing) applyMode() }
        }.start()
    }

    /** Pronunciation on or off, remembered; the page is redrawn once the text is read. */
    private fun setPronunciation(on: Boolean) {
        Pronunciation.setShown(this, on)
        if (!ready) return
        Thread {
            Pronunciation.load(this)
            runOnUiThread { if (!isFinishing && mode != Mode.ARABIC) showText(currentPage, shownMark()) }
        }.start()
    }

    private fun turnMeaning(next: Boolean) {
        val n = currentPage + if (next) 1 else -1
        if (n !in 1..Mushaf.PAGE_COUNT) return
        currentPage = n
        showText(n, shownMark())
        updateBars()
    }

    private fun buildTopBar(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(4), dp(4), dp(8), dp(4))
        background = barBackground(top = false)

        addView(IconView(context, IconView.Kind.BACK, Theme.INK).apply {
            contentDescription = Lang.t("ফিরে যান", "Back")
            isClickable = true
            background = Theme.press(context)
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(48), dp(48)))

        title = TextView(context).apply {
            setTextColor(Theme.INK)
            textSize = 16f
            setPadding(dp(4), 0, dp(8), 0)
            maxLines = 1
        }
        addView(title, LinearLayout.LayoutParams(0, -2, 1f))

        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isClickable = true
            minimumHeight = dp(48)
            setPadding(dp(6), 0, dp(12), 0)
            background = Theme.press(context)
            addView(IconView(context, IconView.Kind.RIBBON, Theme.MARK), LinearLayout.LayoutParams(dp(28), dp(28)))
            addView(TextView(context).apply {
                text = if (khatamSession) Lang.t("খতম: এ পৃষ্ঠা পর্যন্ত", "Khatam: up to here") else Lang.t("এই পৃষ্ঠায় চিহ্ন", "Mark this page")
                setTextColor(Theme.INK)
                textSize = 14f
            })
            setOnClickListener {
                if (!ready) return@setOnClickListener
                putMark(currentPage, Mushaf.page(currentPage).nearestTextLine(1), Khatam.lastTextLine(currentPage))
            }
        }, LinearLayout.LayoutParams(-2, -2))
    }

    /** Page info between the letter-size buttons, then the two reading modes (Arabic, and Arabic with the meaning in the app language) as one ruled strip. */
    private fun buildBottomBar(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(6), dp(16), dp(12))
        background = barBackground(top = true)

        pageInfo = TextView(context).apply {
            setTextColor(Theme.MUTED)
            textSize = 13f
            gravity = Gravity.CENTER
        }
        smaller = sizeButton(Lang.t("অ−", "A−"), -1)
        larger = sizeButton(Lang.t("অ+", "A+"), +1)
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
            addView(smaller, LinearLayout.LayoutParams(dp(48), dp(44)))
            addView(pageInfo, LinearLayout.LayoutParams(0, -2, 1f))
            addView(larger, LinearLayout.LayoutParams(dp(48), dp(44)))
        }, LinearLayout.LayoutParams(-1, -2))

        // Only with the meaning: the mushaf page itself stays as printed.
        pronounceSwitch = android.widget.Switch(context).apply {
            text = Lang.t("উচ্চারণ (ইংরেজি অক্ষরে)", "Pronunciation")
            textSize = 14f
            setTextColor(Theme.INK)
            minHeight = dp(44)
            setPadding(dp(4), 0, 0, 0)
            isChecked = Pronunciation.shown(context)
            visibility = if (mode == Mode.ARABIC) View.GONE else View.VISIBLE
            setOnCheckedChangeListener { _, on -> setPronunciation(on) }
        }
        addView(pronounceSwitch, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })

        val strip = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply {
                setColor(Theme.PAPER)
                setStroke(dp(1), Theme.FRAME_LINE)
            }
        }
        for (m in Mode.available()) {
            val tab = TextView(context).apply {
                text = m.label
                textSize = 14f
                gravity = Gravity.CENTER
                minHeight = dp(44)
                isClickable = true
                setOnClickListener { switchMode(m) }
            }
            modeTabs[m] = tab
            styleTab(tab, m == mode)
            strip.addView(tab, LinearLayout.LayoutParams(0, -2, 1f))
        }
        addView(strip, LinearLayout.LayoutParams(-1, -2))
    }

    private fun styleTab(tab: TextView, selected: Boolean) {
        tab.setTextColor(if (selected) Theme.PAPER else Theme.FRAME_LINE)
        tab.setBackgroundColor(if (selected) Theme.FRAME_LINE else 0)
    }

    private fun barBackground(top: Boolean) = LayerDrawable(arrayOf(
        GradientDrawable().apply { setColor(Theme.RULE) },
        GradientDrawable().apply { setColor(Theme.PAPER) },
    )).apply {
        // A single hairline on the side facing the page, like a ruled line.
        if (top) setLayerInset(1, 0, 1, 0, 0) else setLayerInset(1, 0, 0, 0, 1)
    }

    private fun updateBars() {
        if (!ready) return
        val page = Mushaf.page(currentPage)
        val surah = Mushaf.surahs(this)[page.surah - 1]
        title.text = "${Lang.name(surah)} · ${Lang.t("সূরা", "Surah")} ${Lang.num(surah.id)}"
        // অ− / অ+ : in "শুধু আরবি" step 0 is the mushaf page, larger steps the flowing text.
        val step = if (mode == Mode.ARABIC) ArabicSize.get(this) else TextSize.get(this)
        val max = if (mode == Mode.ARABIC) ArabicSize.max else TextSize.max
        smaller.isEnabled = step > 0; smaller.alpha = if (step > 0) 1f else 0.35f
        larger.isEnabled = step < max; larger.alpha = if (step < max) 1f else 0.35f
        val landscape = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val hint = when {
            largeArabic() -> Lang.t("বড় অক্ষর · অ− চাপতে থাকলে মুসহাফ পৃষ্ঠা", "Large letters · keep pressing A− for the mushaf page")
            mode != Mode.ARABIC -> Lang.t("আয়াতে চেপে ধরলে সেখানে চিহ্ন বসে", "Press and hold an ayah to mark it")
            landscape -> Lang.t("উপর-নিচে সরিয়ে পড়ুন · লাইনে চেপে ধরলে চিহ্ন", "Scroll up and down · hold a line to mark it")
            else -> Lang.t("অক্ষর আরও বড়: অ+ · লাইনে চেপে ধরলে চিহ্ন", "Larger letters: A+ · hold a line to mark it")
        }
        val khatam = if (khatamSession) Lang.t("খতম ${Lang.num(Khatam.percent(this))}% · ", "Khatam ${Khatam.percent(this)}% · ") else ""
        pageInfo.text = "$khatam${Lang.t("পৃষ্ঠা", "Page")} ${Lang.num(currentPage)} / ${Lang.num(Mushaf.PAGE_COUNT)} · ${Lang.t("পারা", "Juz")} ${Lang.num(page.juz)} · $hint"
    }

    private fun showBars(show: Boolean) {
        if (show == barsShown) return
        barsShown = show
        for (v in listOf<View>(topBar, bottomBar)) {
            v.animate().cancel()
            if (show) {
                v.visibility = View.VISIBLE
                v.animate().alpha(1f).setDuration(150).start()
            } else {
                v.animate().alpha(0f).setDuration(150).withEndAction { v.visibility = View.GONE }.start()
            }
        }
    }

    private fun setReadingMark(page: Int, line: Int) {
        val mark = Mark(page, line)
        Bookmark.set(this, mark)
        if (mode == Mode.ARABIC && !largeArabic()) pager.setMark(mark) else showText(currentPage, mark)
        window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        Toast.makeText(this, Lang.t("চিহ্ন রাখা হলো — পৃষ্ঠা ${Theme.bangla(page)}, লাইন ${Theme.bangla(line)}", "Marked — page $page, line $line"), Toast.LENGTH_SHORT).show()
    }

    /**
     * A mark on [page], [line]. Opened from the khatam page, the reader is reading the
     * khatam, so the mark is the khatam's (no question asked); opened anywhere else it
     * is the everyday reading mark, and the khatam is left alone.
     * [khatamLine] is used when the whole page is marked from the top bar.
     */
    private fun putMark(page: Int, line: Int, khatamLine: Int = line) {
        if (khatamSession) setKhatamMark(page, khatamLine) else setReadingMark(page, line)
    }

    private fun setKhatamMark(page: Int, line: Int) {
        val done = Khatam.setMark(this, Mark(page, line))
        val shown = Khatam.mark(this)
        if (mode == Mode.ARABIC && !largeArabic()) pager.setMark(shown) else showText(currentPage, shown)
        window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        updateBars()
        if (done) {
            val n = Khatam.completed(this)
            android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Light_Dialog_Alert)
                .setTitle(Lang.t("খতম সম্পূর্ণ — মাশাআল্লাহ", "Khatam complete — MashaAllah"))
                .setMessage(Lang.t(
                    "আপনি পুরো কুরআন পড়ে শেষ করেছেন। এটা আপনার ${Theme.bangla(n)} নম্বর খতম।",
                    "You have read the whole Quran. This is khatam number $n."))
                .setPositiveButton(Lang.t("আলহামদুলিল্লাহ", "Alhamdulillah"), null)
                .show()
        } else {
            Toast.makeText(this, Lang.t("খতম: ${Theme.bangla(Khatam.percent(this))}% পড়া হলো", "Khatam: ${Khatam.percent(this)}% read"), Toast.LENGTH_SHORT).show()
        }
    }

    private fun dp(v: Int) = Theme.dp(this, v)
}
