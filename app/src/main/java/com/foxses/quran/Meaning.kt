package com.foxses.quran

import android.content.Context

/** How the reader shows the Quran: the mushaf page alone, or each ayah with its meaning. */
enum class Mode(val key: String, private val bn: String, private val enLabel: String, val file: String?) {
    ARABIC("ar", "শুধু আরবি", "Arabic", null),
    BANGLA("bn", "বাংলা অর্থ", "Bangla", "trans_bn.txt"),
    ENGLISH("en", "English", "English", "trans_en.txt");

    val label: String get() = Lang.t(bn, enLabel)

    companion object {
        private const val PREFS = "reader"

        /** The reader's two choices: Arabic alone, or with the meaning in the app's language. */
        fun available(): List<Mode> = if (Lang.en) listOf(ARABIC, ENGLISH) else listOf(ARABIC, BANGLA)

        fun get(context: Context): Mode {
            val k = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("mode", ARABIC.key)
            return available().firstOrNull { it.key == k } ?: ARABIC
        }

        fun set(context: Context, mode: Mode) =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("mode", mode.key).apply()
    }
}

/** Letter size in the meaning view, five steps, remembered (অ− / অ+ in the reader). */
object TextSize {
    private val arabic = floatArrayOf(24f, 28f, 33f, 39f, 46f)
    private val translation = floatArrayOf(15f, 17f, 19f, 21f, 24f)
    const val DEFAULT = 1
    val max get() = arabic.size - 1

    fun get(context: Context): Int =
        context.getSharedPreferences("reader", Context.MODE_PRIVATE).getInt("size", DEFAULT).coerceIn(0, max)

    fun set(context: Context, step: Int) =
        context.getSharedPreferences("reader", Context.MODE_PRIVATE).edit().putInt("size", step.coerceIn(0, max)).apply()

    fun arabicSp(step: Int) = arabic[step.coerceIn(0, max)]
    fun translationSp(step: Int) = translation[step.coerceIn(0, max)]
}

/**
 * Letter size in "শুধু আরবি". Step 0 is the mushaf page itself; the mushaf's
 * sixteen lines must fit the phone's width, so its letters cannot grow. Steps 1–4
 * show the same page's text in large letters, flowing like a book.
 */
object ArabicSize {
    private val sp = floatArrayOf(0f, 30f, 36f, 43f, 52f)
    val max get() = sp.size - 1

    fun get(context: Context): Int =
        context.getSharedPreferences("reader", Context.MODE_PRIVATE).getInt("arSize", 0).coerceIn(0, max)

    fun set(context: Context, step: Int) =
        context.getSharedPreferences("reader", Context.MODE_PRIVATE).edit().putInt("arSize", step.coerceIn(0, max)).apply()

    fun sp(step: Int) = sp[step.coerceIn(0, max)]
}

/** One ayah: its Arabic text and where it sits in the mushaf. */
class Verse(
    val index: Int,
    val surah: Int,
    val ayah: Int,
    val startPage: Int,
    val startLine: Int,
    val endPage: Int,
    val arabic: String,
)

/**
 * Ayah-by-ayah text and translations (assets/verses.tsv, trans_bn.txt, trans_en.txt).
 * Bangla: Taisirul Quran (Tawheed Publication). English: Saheeh International.
 */
object Meaning {
    @Volatile private var verses: Array<Verse>? = null
    private val translations = HashMap<Mode, Array<String>>()

    fun source(mode: Mode): String = when (mode) {
        Mode.BANGLA -> Lang.t("অনুবাদ: তাইসীরুল কুরআন", "Bangla translation: Taisirul Quran")
        Mode.ENGLISH -> Lang.t("ইংরেজি অনুবাদ: Saheeh International", "Translation: Saheeh International")
        Mode.ARABIC -> ""
    }

    /** Ayahs that have at least one word on [page]. Call [load] first. */
    fun onPage(page: Int): List<Verse> =
        verses!!.filter { page in it.startPage..it.endPage }

    fun translation(mode: Mode, verse: Verse): String =
        translations[mode]?.getOrNull(verse.index) ?: ""

    /** Reads the ayah text and the translation for [mode]. Off the main thread. */
    fun load(context: Context, mode: Mode) {
        synchronized(this) {
            if (verses == null) {
                val list = ArrayList<Verse>(6236)
                context.assets.open("verses.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
                    lines.filter { it.isNotBlank() }.forEach { l ->
                        val c = l.split('\t')
                        val (s, a) = c[0].split(':').map { it.toInt() }
                        // NBSP kept: a waqf sign stays on its word when a line breaks.
                        list.add(Verse(list.size, s, a, c[1].toInt(), c[2].toInt(), c[3].toInt(), c[4]))
                    }
                }
                verses = list.toTypedArray()
            }
            val file = mode.file ?: return
            if (translations[mode] == null) {
                translations[mode] = context.assets.open(file).bufferedReader(Charsets.UTF_8)
                    .useLines { it.toList() }.toTypedArray()
            }
        }
    }
}
