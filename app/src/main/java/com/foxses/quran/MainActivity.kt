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
    private lateinit var surahPage: FrameLayout
    private lateinit var khatamPage: KhatamPage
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
        // The last run crashed: show the error so a tester can copy it to us.
        CrashLog.pending(this)?.let { CrashLog.show(this, it); return }
        Lang.load(this)
        // First launch: the reader picks the app's language before anything else.
        if (!Lang.chosen(this)) {
            val chooser = languageChooser()
            setContentView(chooser)
            Edge.apply(this, chooser)
            return
        }
        surahs = try { Mushaf.surahs(this) } catch (e: Exception) { emptyList() }
        shown = surahs

        list = ListView(this).apply {
            divider = null
            setBackgroundColor(Theme.PAPER)
            isVerticalScrollBarEnabled = false
            selector = Theme.press(context)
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
        surahPage = FrameLayout(this).apply {
            setBackgroundColor(Theme.PAPER)
            addView(list, FrameLayout.LayoutParams(-1, -1))
            addView(searchBar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
            addView(searchButton, FrameLayout.LayoutParams(dp(56), dp(56), Gravity.BOTTOM or Gravity.END).apply {
                setMargins(0, 0, dp(20), dp(24))
            })
        }
        khatamPage = KhatamPage(this).apply { visibility = View.GONE }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Theme.PAPER)
            addView(FrameLayout(context).apply {
                addView(surahPage, FrameLayout.LayoutParams(-1, -1))
                addView(khatamPage, FrameLayout.LayoutParams(-1, -1))
            }, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(buildNav(), LinearLayout.LayoutParams(-1, -2))
        }
        showTab(0)
        setContentView(if (surahs.isEmpty()) errorView() else root)
        Edge.apply(this, if (surahs.isEmpty()) window.decorView.findViewById<ViewGroup>(android.R.id.content).getChildAt(0) else root)

        // Warm the page data while the reader picks a surah; the khatam page needs it for its numbers.
        Thread {
            runCatching { Mushaf.load(this) }
            runOnUiThread { if (!isFinishing && tab == 1) khatamPage.render() }
        }.start()
    }

    override fun onResume() {
        super.onResume()
        if (::resume.isInitialized) refresh()
    }

    /** The resume card and, if open, the khatam page, after a return from the reader. */
    private fun refresh() {
        renderResume()
        if (tab == 1) khatamPage.render()
    }

    /**
     * Shown once, on first launch: the page emblem, the Quran's name, the two
     * languages, each written in itself, and a link to the website, where the
     * sources and credits are listed.
     */
    private fun languageChooser(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        setBackgroundColor(Theme.PAPER)
        setPadding(dp(32), dp(32), dp(32), dp(32))
        addView(View(context).apply { background = getDrawable(R.drawable.logo_art) },
            LinearLayout.LayoutParams(dp(160), dp(160)))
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
                background = FrameDrawable(context, thin = true)
                foreground = Theme.press(context)
                setOnClickListener {
                    Lang.set(this@MainActivity, english)
                    recreate()
                }
            }, LinearLayout.LayoutParams(-1, dp(60)).apply { setMargins(0, 0, 0, dp(14)) })
        }
        // Opens in the phone's browser, so the app itself still needs no internet permission.
        addView(TextView(context).apply {
            // Label quiet, only the address underlined, as a link.
            val label = "ওয়েবসাইট দেখুন  ·  Visit our website\n"
            text = android.text.SpannableString(label + "alquran.foxses.com").apply {
                setSpan(android.text.style.ForegroundColorSpan(Theme.MUTED), 0, label.length, 0)
                setSpan(android.text.style.UnderlineSpan(), label.length, length, 0)
            }
            textSize = 14f
            setTextColor(Theme.FRAME_LINE)
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.3f)
            setPadding(dp(12), dp(14), dp(12), dp(14))
            isClickable = true
            background = Theme.press(context)
            contentDescription = "Visit our website alquran.foxses.com"
            setOnClickListener { openWebsite() }
        }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, dp(10), 0, 0) })
    }

    private fun openWebsite() {
        runCatching {
            startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://alquran.foxses.com/")))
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
                background = Theme.press(context)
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
        when {
            ::searchBar.isInitialized && searchBar.visibility == View.VISIBLE -> closeSearch()
            tab == 1 -> showTab(0)
            else -> super.onBackPressed()
        }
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
            background = Theme.press(context)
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

    /**
     * Two tabs along the bottom: সূরা (the list) and খতম (its own page). Text only,
     * the chosen one in green with a short green rule above it.
     */
    private fun buildNav(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        background = android.graphics.drawable.LayerDrawable(arrayOf(
            android.graphics.drawable.ColorDrawable(Theme.RULE),
            android.graphics.drawable.ColorDrawable(Theme.PAPER),
        )).apply { setLayerInset(1, 0, 1, 0, 0) }
        for ((i, label) in listOf(Lang.t("সূরা", "Surahs"), Lang.t("খতম", "Khatam")).withIndex()) {
            val tab = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isClickable = true
                background = Theme.press(context)
                contentDescription = label
                addView(View(context), LinearLayout.LayoutParams(dp(28), dp(3)))
                addView(TextView(context).apply {
                    text = label
                    textSize = 15f
                    gravity = Gravity.CENTER
                    setPadding(0, dp(10), 0, dp(12))
                })
                setOnClickListener { showTab(i) }
            }
            tabs += tab
            addView(tab, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }

    private val tabs = ArrayList<LinearLayout>()
    private var tab = 0
    private var tabBack: Any? = null

    private fun showTab(i: Int) {
        tab = i
        if (i == 1 && searchBar.visibility == View.VISIBLE) closeSearch()
        surahPage.visibility = if (i == 0) View.VISIBLE else View.GONE
        khatamPage.visibility = if (i == 1) View.VISIBLE else View.GONE
        if (i == 1) { khatamPage.render(); khatamPage.scrollTo(0, 0) }
        tabs.forEachIndexed { n, t ->
            val on = n == i
            t.getChildAt(0).setBackgroundColor(if (on) Theme.FRAME_LINE else 0)
            (t.getChildAt(1) as TextView).apply {
                setTextColor(if (on) Theme.FRAME_LINE else Theme.MUTED)
                setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
            }
            t.isSelected = on
        }
        // Android 13+: the back gesture on the khatam tab returns to the surah list.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (i == 1 && tabBack == null) {
                val cb = OnBackInvokedCallback { showTab(0) }
                onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, cb)
                tabBack = cb
            } else if (i == 0) {
                (tabBack as? OnBackInvokedCallback)?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }
                tabBack = null
            }
        }
    }

    private fun renderResume() {
        resume.removeAllViews()
        val mark = Bookmark.get(this) ?: return
        val pageSurah = surahAt(mark.page)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(12), dp(14))
            background = FrameDrawable(this@MainActivity)
            isClickable = true
            foreground = Theme.press(context)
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
            val row = (convertView as? SurahRow) ?: SurahRow(this@MainActivity, khatam = false)
            row.bind(shown[position])
            return row
        }
    }

    private fun dp(v: Int) = Theme.dp(this, v)
}
