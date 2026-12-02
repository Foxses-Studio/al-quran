package com.foxses.quran

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

/**
 * The 114 surahs. Tap one to open its first page. When a reading mark exists,
 * a card on top takes the reader straight back to it.
 */
class MainActivity : Activity() {
    private lateinit var list: ListView
    private lateinit var resume: FrameLayout
    private lateinit var empty: TextView
    private val adapter = SurahAdapter()
    private var surahs: List<Surah> = emptyList()
    /** The surahs matching the search box. */
    private var shown: List<Surah> = emptyList()
    private var query = ""
    private lateinit var searchBar: LinearLayout
    private lateinit var searchField: EditText
    private lateinit var searchButton: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Lang.load(this)
        // First launch: the reader picks the app's language before anything else.
        if (!Lang.chosen(this)) {
            setContentView(languageChooser().also { Edge.apply(this, it) })
            return
        }
        surahs = try { Mushaf.surahs(this) } catch (e: Exception) { emptyList() }
        shown = surahs

        list = ListView(this).apply {
            divider = null
            setBackgroundColor(Theme.PAPER)
            isVerticalScrollBarEnabled = false
            selector = getDrawable(android.R.drawable.list_selector_background)
        }
        list.addHeaderView(buildHeader(), null, false)
        resume = FrameLayout(this)
        list.addHeaderView(resume, null, false)
        empty = TextView(this).apply {
            textSize = 15f
            setTextColor(Theme.MUTED)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(32), dp(24), dp(32))
            visibility = View.GONE
        }
        list.addFooterView(empty, null, false)
        list.addFooterView(credits(), null, false)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            val s = shown.getOrNull(position - list.headerViewsCount) ?: return@setOnItemClickListener
            ReaderActivity.open(this, s.startPage)
        }

        // Room under the last row for the search button.
        list.setPadding(0, 0, 0, dp(88))
        list.clipToPadding = false

        searchBar = buildSearch()
        searchButton = buildSearchButton()
        val root = FrameLayout(this).apply {
            setBackgroundColor(Theme.PAPER)
            addView(list, FrameLayout.LayoutParams(-1, -1))
            addView(searchBar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
            addView(searchButton, FrameLayout.LayoutParams(dp(56), dp(56), Gravity.BOTTOM or Gravity.END).apply {
                setMargins(0, 0, dp(20), dp(24))
            })
        }
        setContentView(if (surahs.isEmpty()) errorView() else root)
        Edge.apply(this, if (surahs.isEmpty()) window.decorView.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) else root)

        // Warm the page data while the reader picks a surah.
        Thread { runCatching { Mushaf.load(this) } }.start()
    }

    override fun onResume() {
        super.onResume()
        if (::resume.isInitialized) renderResume()
    }

    /**
     * Shown once, on first launch: the page emblem, the Quran's name, and the two
     * languages, each written in itself.
     */
    /**
     * Sources and credits under the list, as the Quran Foundation terms and the
     * translations' publishers ask; also the version and the app's promises.
     */
    private fun credits(): View = TextView(this).apply {
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: ""
        text = Lang.t(
            "উৎস: কুরআনের লেখা, ইন্দো-পাক ১৬ লাইনের বিন্যাস ও font — Quran.com। Quran data provided by Quran Foundation (quran.foundation)।\n" +
                "বাংলা অনুবাদ: তাইসীরুল কুরআন (তাওহীদ পাবলিকেশন্স)। ইংরেজি অনুবাদ: Saheeh International।\n\n" +
                "আল কুরআন $version · Foxses Studio\nকোনো বিজ্ঞাপন নেই, কোনো তথ্য সংগ্রহ নেই, internet ছাড়াই চলে।",
            "Sources: Quran text, IndoPak 16-line layout and font — Quran.com. Quran data provided by Quran Foundation (quran.foundation).\n" +
                "Bangla translation: Taisirul Quran (Tawheed Publication). English translation: Saheeh International.\n\n" +
                "Al Quran $version · Foxses Studio\nNo ads, no data collected, works without internet.",
        )
        textSize = 12f
        setTextColor(Theme.MUTED)
        setLineSpacing(0f, 1.25f)
        setPadding(dp(20), dp(24), dp(20), dp(16))
    }

    private fun languageChooser(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Theme.PAPER)
        setPadding(dp(32), dp(32), dp(32), dp(32))
        addView(View(context).apply { background = getDrawable(R.drawable.ic_launcher_foreground) },
            LinearLayout.LayoutParams(dp(120), dp(120)))
        addView(TextView(context).apply {
            text = "القرآن الكريم"
            typeface = Theme.quran(context)
            textSize = 34f
            setTextColor(Theme.INK)
            gravity = Gravity.CENTER
        })
        addView(TextView(context).apply {
            text = "ভাষা বেছে নিন  ·  Choose your language"
            textSize = 14f
            setTextColor(Theme.MUTED)
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(28))
        })
        for ((label, english) in listOf("বাংলা" to false, "English" to true)) {
            addView(TextView(context).apply {
                text = label
                textSize = 20f
                setTextColor(Theme.FRAME_LINE)
                gravity = Gravity.CENTER
                isClickable = true
                background = FrameDrawable(thin = true)
                foreground = getDrawable(android.R.drawable.list_selector_background)
                setOnClickListener {
                    Lang.set(this@MainActivity, english)
                    recreate()
                }
            }, LinearLayout.LayoutParams(-1, dp(60)).apply { setMargins(0, 0, 0, dp(14)) })
        }
    }

    private fun buildHeader(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(20), dp(20), dp(14))
        // One row: the other language, quietly, at the start; the Quran's name at the end.
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(8), 0, dp(12), 0)
                minimumHeight = dp(44)
                isClickable = true
                background = context.getDrawable(android.R.drawable.list_selector_background)
                contentDescription = Lang.t("Switch to English", "বাংলায় দেখুন")
                addView(IconView(context, IconView.Kind.GLOBE, Theme.FRAME_LINE), LinearLayout.LayoutParams(dp(24), dp(24)))
                addView(TextView(context).apply {
                    text = Lang.t("English", "বাংলা")
                    textSize = 14f
                    setTextColor(Theme.FRAME_LINE)
                    setPadding(dp(6), 0, 0, 0)
                })
                setOnClickListener {
                    Lang.set(this@MainActivity, !Lang.en)
                    recreate()
                }
            }, LinearLayout.LayoutParams(-2, -2))
            addView(TextView(context).apply {
                text = "القرآن الكريم"
                typeface = Theme.quran(context)
                textSize = 30f
                setTextColor(Theme.INK)
                gravity = Gravity.RIGHT // absolute: END on Arabic text means left
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }, LinearLayout.LayoutParams(-1, -2))
        addView(TextView(context).apply {
            text = Lang.t("সূরা · ১১৪ · ইন্দো-পাক ১৬ লাইন", "114 surahs · IndoPak 16-line mushaf")
            textSize = 13f
            setTextColor(Theme.MUTED)
            gravity = Gravity.END
        }, LinearLayout.LayoutParams(-1, -2))
    }

    /** Round blue button, bottom right: opens the search bar. */
    private fun buildSearchButton(): View = IconView(this, IconView.Kind.SEARCH, Theme.PAPER).apply {
        contentDescription = Lang.t("সূরা খুঁজুন", "Search surahs")
        isClickable = true
        elevation = dp(3).toFloat()
        background = android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x33FFFFFF),
            android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(Theme.FRAME_LINE)
            }, null)
        setOnClickListener { openSearch() }
    }

    /** Android 13+ back gesture (predictive back, on by default for API 36): closes the search. */
    private var searchBack: Any? = null

    private fun openSearch() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && searchBack == null) {
            val cb = OnBackInvokedCallback { closeSearch() }
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb)
            searchBack = cb
        }
        searchButton.visibility = View.GONE
        searchBar.visibility = View.VISIBLE
        searchField.requestFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(searchField, 0)
    }

    private fun closeSearch() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            (searchBack as? OnBackInvokedCallback)?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
            searchBack = null
        }
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(searchField.windowToken, 0)
        searchField.setText("")
        searchBar.visibility = View.GONE
        searchButton.visibility = View.VISIBLE
    }

    /** Android 8–12: the back button closes the search. */
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::searchBar.isInitialized && searchBar.visibility == View.VISIBLE) closeSearch() else super.onBackPressed()
    }

    /** The search bar at the bottom, just above the keyboard; hidden until the button is tapped. */
    private fun buildSearch(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(8), dp(6), dp(4), dp(6))
        visibility = View.GONE
        addView(IconView(context, IconView.Kind.SEARCH, Theme.FRAME_LINE), LinearLayout.LayoutParams(dp(40), dp(40)))
        val field = EditText(context).apply {
            hint = Lang.t("সূরা খুঁজুন — নাম বা নম্বর", "Search a surah — name or number")
            textSize = 16f
            setTextColor(Theme.INK)
            setHintTextColor(Theme.MUTED)
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            background = null
            setPadding(dp(4), dp(10), dp(4), dp(10))
        }
        searchField = field
        // ✕ closes the search and brings the full list back.
        val close = IconView(context, IconView.Kind.CLOSE, Theme.MUTED).apply {
            contentDescription = Lang.t("খোঁজা বন্ধ করুন", "Close search")
            isClickable = true
            background = context.getDrawable(android.R.drawable.list_selector_background)
            setOnClickListener { closeSearch() }
        }
        field.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                query = s?.toString() ?: ""
                applySearch()
            }
        })
        field.setOnEditorActionListener { v, _, _ ->
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(v.windowToken, 0)
            true
        }
        addView(field, LinearLayout.LayoutParams(0, -2, 1f))
        addView(close, LinearLayout.LayoutParams(dp(44), dp(44)))
        // The mushaf's blue rule along the top edge.
        background = android.graphics.drawable.LayerDrawable(arrayOf(
            android.graphics.drawable.ColorDrawable(Theme.FRAME_LINE),
            android.graphics.drawable.ColorDrawable(Theme.PAPER),
        )).apply { setLayerInset(1, 0, dp(1), 0, 0) }
    }

    private fun applySearch() {
        shown = Search.filter(surahs, query)
        adapter.notifyDataSetChanged()
        // While searching, the resume card steps aside; an empty result says so.
        resume.visibility = if (query.isBlank()) View.VISIBLE else View.GONE
        empty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        empty.text = Lang.t("\"$query\" নামে কোনো সূরা মেলেনি", "No surah matches \"$query\"")
        list.setSelection(0)
    }

    private fun renderResume() {
        resume.removeAllViews()
        val mark = Bookmark.get(this) ?: return
        val pageSurah = surahAt(mark.page)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(12), dp(14))
            background = FrameDrawable()
            isClickable = true
            foreground = getDrawable(android.R.drawable.list_selector_background)
            contentDescription = Lang.t("যেখানে থেমেছিলেন: পৃষ্ঠা ${mark.page}", "Continue reading: page ${mark.page}")
            setOnClickListener { ReaderActivity.open(this@MainActivity, mark.page) }
        }
        card.addView(IconView(this, IconView.Kind.RIBBON, Theme.MARK), LinearLayout.LayoutParams(dp(30), dp(40)))
        card.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, dp(8), 0)
            addView(TextView(context).apply {
                text = Lang.t("যেখানে থেমেছিলেন", "Continue reading")
                textSize = 13f
                setTextColor(Theme.MUTED)
            })
            addView(TextView(context).apply {
                text = pageSurah?.let { "${Lang.name(it)} (${Lang.meaning(it)})" } ?: ""
                textSize = 17f
                setTextColor(Theme.INK)
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(TextView(context).apply {
                text = "${Lang.t("পৃষ্ঠা", "Page")} ${Lang.num(mark.page)} · ${Lang.t("লাইন", "line")} ${Lang.num(mark.line)}"
                textSize = 13f
                setTextColor(Theme.MUTED)
            })
        }, LinearLayout.LayoutParams(0, -2, 1f))
        card.addView(TextView(this).apply {
            text = pageSurah?.arabic ?: ""
            typeface = Theme.quran(context)
            textSize = 26f
            setTextColor(Theme.INK)
        })
        resume.addView(card, FrameLayout.LayoutParams(-1, -2).apply { setMargins(dp(16), dp(4), dp(16), dp(16)) })
    }

    /** The surah being read on a page: the last one that starts on or before it. */
    private fun surahAt(page: Int): Surah? = surahs.lastOrNull { it.startPage <= page }

    private fun errorView() = TextView(this).apply {
        text = Lang.t("কুরআনের ডেটা পড়া যায়নি। অ্যাপটি আবার ইনস্টল করুন।", "The Quran data could not be read. Please reinstall the app.")
        setTextColor(Theme.INK)
        textSize = 16f
        gravity = Gravity.CENTER
        setPadding(dp(24), dp(24), dp(24), dp(24))
    }

    private inner class SurahAdapter : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int) = shown[position]
        override fun getItemId(position: Int) = shown[position].id.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val row = (convertView as? SurahRow) ?: SurahRow()
            row.bind(shown[position])
            return row
        }
    }

    /**
     * One surah: the number in a lozenge (the motif of the mushaf's border), the name
     * with its meaning and ayah count, and on the right the Arabic name with the page
     * and Makki/Madani. Every line stays one line. A ruled line underneath.
     */
    private inner class SurahRow : LinearLayout(this@MainActivity) {
        private val number = TextView(context).apply {
            textSize = 12f
            setTextColor(Theme.FRAME_LINE)
            gravity = Gravity.CENTER
            background = Lozenge()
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
            where.text = "${Lang.t("পৃ.", "p.")} ${Lang.num(s.startPage)} · ${if (s.makki) Lang.t("মক্কী", "Makki") else Lang.t("মাদানী", "Madani")}"
            contentDescription = Lang.t("সূরা ${s.id}, ${s.bangla}, পৃষ্ঠা ${s.startPage}", "Surah ${s.id}, ${s.simple}, page ${s.startPage}")
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            canvas.drawLine(dp(16).toFloat(), height - 1f, width - dp(20).toFloat(), height - 1f, rule)
        }
    }

    /** A lozenge in the frame's blue: light band, paper centre, two fine rules. */
    private inner class Lozenge : android.graphics.drawable.Drawable() {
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
            stroke.strokeWidth = Theme.dp(this@MainActivity, 1.2f)
            canvas.drawPath(path, stroke)
            diamond(cx, cy, r * 0.78f)
            fill.color = Theme.PAPER
            canvas.drawPath(path, fill)
            stroke.strokeWidth = Theme.dp(this@MainActivity, 0.6f)
            canvas.drawPath(path, stroke)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
    }

    /** The mushaf's double blue rule, used for the number boxes and the resume card. */
    private inner class FrameDrawable(private val thin: Boolean = false) : android.graphics.drawable.Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Theme.FRAME_LINE }
        private val f = Paint().apply { color = if (thin) Theme.PAPER else Theme.FRAME_FILL }
        private val inner = Paint().apply { color = Theme.PAPER }

        override fun draw(canvas: Canvas) {
            val b = bounds
            canvas.drawRect(b, f)
            val band = if (thin) 0f else Theme.dp(this@MainActivity, 6f)
            if (band > 0) canvas.drawRect(b.left + band, b.top + band, b.right - band, b.bottom - band, inner)
            p.strokeWidth = Theme.dp(this@MainActivity, if (thin) 1f else 1.4f)
            canvas.drawRect(b.left + 1f, b.top + 1f, b.right - 1f, b.bottom - 1f, p)
            val gap = Theme.dp(this@MainActivity, if (thin) 3f else 6f)
            p.strokeWidth = Theme.dp(this@MainActivity, 0.7f)
            canvas.drawRect(b.left + gap, b.top + gap, b.right - gap, b.bottom - gap, p)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = android.graphics.PixelFormat.OPAQUE
    }

    private fun dp(v: Int) = Theme.dp(this, v)
}
