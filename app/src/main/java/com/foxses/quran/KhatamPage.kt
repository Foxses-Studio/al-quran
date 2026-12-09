package com.foxses.quran

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

/**
 * The khatam tab: its own quiet page, so the surah list stays clean. With no khatam
 * running it explains the idea and offers to start one. While one runs: how far it
 * has got, a button straight back to where it stopped, a few plain numbers, and
 * the 114 surahs with what this khatam has read of each.
 */
class KhatamPage(private val activity: Activity) : ScrollView(activity) {
    private val body = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }

    init {
        setBackgroundColor(Theme.PAPER)
        isVerticalScrollBarEnabled = false
        addView(body, LayoutParams(-1, -2))
    }

    fun render() {
        body.removeAllViews()
        body.addView(title())
        if (Khatam.active(activity)) running() else idle()
    }

    private fun title() = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(6))
        addView(TextView(context).apply {
            text = Lang.t("খতম", "Khatam")
            textSize = 26f
            setTextColor(Theme.INK)
            setTypeface(typeface, Typeface.BOLD)
        })
        addView(TextView(context).apply {
            text = Lang.t("পুরো কুরআন শুরু থেকে শেষ পর্যন্ত পড়া", "Reading the whole Quran, from the first page to the last")
            textSize = 14f
            setTextColor(Theme.MUTED)
        })
    }

    /** No khatam running: how it works, and the one button. */
    private fun idle() {
        val steps = listOf(
            Lang.t("নিচের বোতামে খতম শুরু করুন।", "Start a khatam with the button below."),
            Lang.t("এই পাতা থেকে পড়তে যান। যেখানে থামবেন, সেই লাইনে চেপে ধরুন — খতমে গোনা হবে।", "Open the reader from this page. Where you stop, hold the line — it counts for the khatam."),
            Lang.t("এখানে দেখবেন কত % পড়া হলো, আর এক চাপে সেখানে ফিরে যাবেন।", "Here you see the percent read, and one tap takes you back there."),
        )
        body.addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(8))
            steps.forEachIndexed { i, step ->
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    setPadding(0, 0, 0, dp(14))
                    addView(TextView(context).apply {
                        text = Lang.num(i + 1)
                        textSize = 12f
                        gravity = Gravity.CENTER
                        setTextColor(Theme.FRAME_LINE)
                        background = Lozenge(context)
                    }, LinearLayout.LayoutParams(dp(32), dp(32)))
                    addView(TextView(context).apply {
                        text = step
                        textSize = 15f
                        setTextColor(Theme.INK)
                        setPadding(dp(14), dp(4), 0, 0)
                        setLineSpacing(0f, 1.25f)
                    }, LinearLayout.LayoutParams(0, -2, 1f))
                })
            }
            addView(TextView(context).apply {
                text = Lang.t("সূরা tab থেকে খুলে পড়লে সেটা সাধারণ পড়া — তার চিহ্ন খতমে গোনা হয় না।", "Reading opened from the Surahs tab is everyday reading — its mark never counts for the khatam.")
                textSize = 13f
                setTextColor(Theme.MUTED)
                setPadding(0, dp(2), 0, dp(20))
            })
            addView(primaryButton(Lang.t("খতম শুরু করুন", "Start a khatam")) { askStart() })
        })
        val done = Khatam.completed(activity)
        if (done > 0) body.addView(stats(listOf(Lang.t("সম্পূর্ণ খতম", "Khatams completed") to Lang.num(done))))
    }

    /** A khatam is running. */
    private fun running() {
        val m = Khatam.mark(activity)
        val pct = Khatam.percent(activity)
        body.addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(8))
            addView(TextView(context).apply {
                text = "${Lang.num(pct)}%"
                textSize = 44f
                setTextColor(Theme.FRAME_LINE)
                setTypeface(typeface, Typeface.BOLD)
            })
            addView(ProgressBand(context, pct / 100f, m != null), LinearLayout.LayoutParams(-1, dp(12)).apply { setMargins(0, dp(2), 0, dp(10) ) })
            addView(TextView(context).apply {
                text = if (m == null) Lang.t("এখনো কোনো খতম-চিহ্ন নেই। নিচের বোতাম দিয়ে পড়ুন, থামার লাইনে চেপে ধরুন।", "No khatam mark yet. Read from the button below and hold the line where you stop.")
                    else Lang.t("পৃষ্ঠা ${Lang.num(m.page)} · লাইন ${Lang.num(m.line)} পর্যন্ত পড়া", "Read up to page ${m.page}, line ${m.line}")
                textSize = 15f
                setTextColor(Theme.INK)
                setPadding(0, 0, 0, dp(18))
            })
            addView(primaryButton(Lang.t(if (m == null) "পড়া শুরু করুন" else "যেখানে থেমেছেন, সেখান থেকে পড়ুন", if (m == null) "Start reading" else "Continue where you stopped")) {
                ReaderActivity.open(activity, continuePage(m), khatam = true)
            })
        })

        // A few plain numbers.
        val rows = ArrayList<Pair<String, String>>()
        if (m != null && Mushaf.loaded) {
            rows += Lang.t("এখন যে পারা", "Current juz") to Lang.t("${Lang.num(Mushaf.page(m.page).juz)} / ${Lang.num(30)}", "${Mushaf.page(m.page).juz} of 30")
        }
        if (Mushaf.loaded) {
            val surahsDone = (1..114).count { Khatam.surahPercent(activity, it) == 100 }
            rows += Lang.t("সূরা পড়া শেষ", "Surahs finished") to Lang.t("${Lang.num(surahsDone)} / ${Lang.num(114)}", "$surahsDone of 114")
        }
        val left = Mushaf.PAGE_COUNT - (m?.page ?: 0)
        rows += Lang.t("বাকি পৃষ্ঠা", "Pages left") to Lang.num(left)
        val days = ((System.currentTimeMillis() - Khatam.since(activity)) / 86_400_000L).toInt() + 1
        rows += Lang.t("শুরু", "Started") to "${date(Khatam.since(activity))} · ${Lang.t("${Lang.num(days)} দিন", if (days == 1) "1 day" else "$days days")}"
        val done = Khatam.completed(activity)
        if (done > 0) rows += Lang.t("সম্পূর্ণ খতম", "Khatams completed") to Lang.num(done)
        body.addView(stats(rows))

        body.addView(TextView(activity).apply {
            text = Lang.t("খতম বন্ধ করুন", "Stop this khatam")
            textSize = 14f
            setTextColor(Theme.FRAME_LINE)
            setPadding(dp(20), dp(12), dp(20), dp(12))
            isClickable = true
            background = Theme.press(context)
            setOnClickListener { askStop() }
        }, LinearLayout.LayoutParams(-2, -2).apply { setMargins(0, 0, 0, dp(12)) })

        // The surahs, with what this khatam has read of each.
        body.addView(TextView(activity).apply {
            text = Lang.t("সূরা অনুযায়ী", "By surah")
            textSize = 13f
            setTextColor(Theme.MUTED)
            setPadding(dp(20), dp(8), dp(20), dp(4))
        })
        for (s in Mushaf.surahs(activity)) {
            body.addView(SurahRow(activity, khatam = true).apply {
                bind(s)
                isClickable = true
                background = Theme.press(context)
                setOnClickListener { ReaderActivity.open(activity, s.startPage, khatam = true) }
            })
        }
        body.addView(View(activity), LinearLayout.LayoutParams(-1, dp(24)))
    }

    /** The page to open to carry on: the next page once a page is finished. */
    private fun continuePage(m: Mark?): Int = when {
        m == null -> 1
        Mushaf.loaded && m.line >= Khatam.lastTextLine(m.page) -> (m.page + 1).coerceAtMost(Mushaf.PAGE_COUNT)
        else -> m.page
    }

    /** Label on the left, value on the right, a ruled line under each. */
    private fun stats(rows: List<Pair<String, String>>) = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(14), dp(20), dp(8))
        for ((label, value) in rows) {
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(44)
                addView(TextView(context).apply {
                    text = label
                    textSize = 14f
                    setTextColor(Theme.MUTED)
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(TextView(context).apply {
                    text = value
                    textSize = 15f
                    setTextColor(Theme.INK)
                    setTypeface(typeface, Typeface.BOLD)
                })
            })
            addView(View(context).apply { setBackgroundColor(Theme.RULE) }, LinearLayout.LayoutParams(-1, 1))
        }
    }

    /** Full-width green button with paper-coloured text. */
    private fun primaryButton(label: String, onClick: () -> Unit) = TextView(activity).apply {
        text = label
        textSize = 16f
        gravity = Gravity.CENTER
        setTextColor(Theme.PAPER)
        setTypeface(typeface, Typeface.BOLD)
        minHeight = dp(52)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        isClickable = true
        background = RippleDrawable(android.content.res.ColorStateList.valueOf(0x33FFFFFF),
            GradientDrawable().apply { setColor(Theme.FRAME_LINE); cornerRadius = dp(2).toFloat() }, null)
        setOnClickListener { onClick() }
    }

    private fun date(ms: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        val d = c.get(Calendar.DAY_OF_MONTH); val m = c.get(Calendar.MONTH); val y = c.get(Calendar.YEAR)
        val bn = arrayOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
        val en = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return Lang.t("${Theme.bangla(d)} ${bn[m]} ${Theme.bangla(y)}", "$d ${en[m]} $y")
    }

    /** Start from the first page, or — if there is a reading mark — count up to it as read. */
    private fun askStart() {
        val mark = Bookmark.get(activity)
        val b = AlertDialog.Builder(activity, android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle(Lang.t("খতম শুরু করবেন?", "Start a khatam?"))
            .setMessage(Lang.t("কোথা থেকে গুনব?", "Where should it count from?"))
            .setPositiveButton(Lang.t("শুরু থেকে", "From the beginning")) { _, _ -> Khatam.start(activity, null); render() }
            .setNegativeButton(Lang.t("থাক", "Cancel"), null)
        if (mark != null) b.setNeutralButton(Lang.t("পৃষ্ঠা ${Lang.num(mark.page)} পর্যন্ত পড়া", "Read up to page ${mark.page}")) { _, _ ->
            Khatam.start(activity, mark); render()
        }
        b.show()
    }

    private fun askStop() {
        AlertDialog.Builder(activity, android.R.style.Theme_Material_Light_Dialog_Alert)
            .setTitle(Lang.t("খতম বন্ধ করবেন?", "Stop the khatam?"))
            .setMessage(Lang.t("এই খতমের হিসাব মুছে যাবে। সম্পূর্ণ খতমের সংখ্যা থাকবে।", "This khatam's progress will be cleared. Completed khatams are kept."))
            .setPositiveButton(Lang.t("বন্ধ করুন", "Stop")) { _, _ -> Khatam.stop(activity); render() }
            .setNegativeButton(Lang.t("থাক", "Cancel"), null)
            .show()
    }

    private fun dp(v: Int) = Theme.dp(activity, v)
}
