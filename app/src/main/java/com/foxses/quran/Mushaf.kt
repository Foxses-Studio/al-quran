package com.foxses.quran

import android.content.Context
import android.graphics.Paint

/**
 * The IndoPak 16-line mushaf (Quran.com mushaf 7, 548 pages), read once from
 * assets/ made by tools/fetch-data.mjs. The text is never edited by hand.
 */
class Surah(
    val id: Int,
    val arabic: String,
    /** Latin name, e.g. Al-Baqarah. */
    val simple: String,
    /** Bangla meaning of the name, e.g. বকনা-বাছুর. */
    val meaning: String,
    val verses: Int,
    val makki: Boolean,
    val startPage: Int,
    /** Bangla spelling of the name, e.g. আল-বাকারা. */
    val bangla: String,
    /** English meaning of the name, e.g. The Cow. */
    val meaningEn: String,
) {
    /** Folded name keys for search (see [Search.fold]). */
    val keys: List<String> = listOf(bangla, simple, meaning, arabic, meaningEn).map { Search.fold(it) }
    val skeletons: List<String> = keys.map { Search.skeleton(it) }
}

/**
 * One printed line. type: W words · S surah title · B bismillah · H title and
 * bismillah on one line · E empty. For W, [widths] holds each word's width at
 * text size [Mushaf.MEASURE_SIZE] and [natural] the whole line with normal gaps.
 */
class Row(
    val line: Int,
    val type: Char,
    val surah: Int,
    val words: Array<String>,
    val widths: FloatArray,
    val natural: Float,
)

class Page(val number: Int, val juz: Int, val rows: List<Row>) {
    /** Surah named in the page header: the one the page's first line belongs to. */
    val surah: Int = rows.firstOrNull { it.type != 'E' }?.surah ?: 1

    fun row(line: Int): Row? = rows.firstOrNull { it.line == line }

    /** Nearest line with words, so a bookmark always points at text. */
    fun nearestTextLine(line: Int): Int =
        rows.filter { it.type == 'W' }.minByOrNull { kotlin.math.abs(it.line - line) }?.line ?: line
}

object Mushaf {
    const val PAGE_COUNT = 548
    const val LINES = 16
    const val MEASURE_SIZE = 100f
    /**
     * Space between words, as a share of the text size. The Taj print sets words
     * almost touching; 0.28 (1.0–1.6) spent a sixth of every line on gaps (1.7).
     */
    const val GAP = 0.14f

    /**
     * Letters are drawn 10% narrower than the font, like the print’s tall, narrow
     * naskh — the same line width then holds larger letters (1.7).
     */
    const val CONDENSE = 0.9f

    @Volatile private var pages: Array<Page>? = null
    private var surahList: List<Surah>? = null

    /**
     * Width (at MEASURE_SIZE) that half the lines fit in; sets the text size. The
     * longer lines are narrowed a little, which keeps the letters large and dense
     * like the print (1.7, with GAP and CONDENSE; compared with the photo of page 234).
     */
    var typicalLine = 1f
        private set
    var bismillah: Array<String> = emptyArray()
        private set
    var bismillahWidths = FloatArray(0)
        private set

    val loaded: Boolean get() = pages != null

    /** Para names (opening words of each para, from assets/juz.tsv), index 0 = para 1. */
    var paraNames: Array<String> = Array(30) { "" }
        private set

    fun surahs(context: Context): List<Surah> = surahList ?: synchronized(this) {
        surahList ?: context.assets.open("surahs.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.filter { it.isNotBlank() }.map { l ->
                val c = l.split('\t')
                Surah(c[0].toInt(), c[1], c[2], c[3], c[4].toInt(), c[5] == "makkah", c[6].toInt(), c.getOrNull(7) ?: c[2], c.getOrNull(8) ?: "")
            }.toList()
        }.also { surahList = it }
    }

    fun page(number: Int): Page = pages!![number.coerceIn(1, PAGE_COUNT) - 1]

    /** Reads and measures every line. Takes a few hundred ms; call off the main thread. */
    fun load(context: Context) {
        if (pages != null) return
        synchronized(this) {
            if (pages != null) return
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Theme.quran(context)
                textSize = MEASURE_SIZE
            }
            val gap = GAP * MEASURE_SIZE

            val juz = IntArray(PAGE_COUNT + 1)
            context.assets.open("pagemeta.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.filter { it.isNotBlank() }.forEach { l ->
                    val c = l.split('\t'); juz[c[0].toInt()] = c[1].toInt()
                }
            }

            val names = Array(30) { "" }
            context.assets.open("juz.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.filter { it.isNotBlank() }.forEach { l ->
                    val c = l.split('\t'); names[c[0].toInt() - 1] = c[1]
                }
            }
            paraNames = names

            val byPage = Array(PAGE_COUNT + 1) { ArrayList<Row>(LINES) }
            val fullLines = ArrayList<Float>(9000)
            context.assets.open("pages.txt").bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.filter { it.isNotBlank() }.forEach { l ->
                    val c = l.split('\t')
                    val page = c[0].toInt()
                    val line = c[1].toInt()
                    val type = c[2][0]
                    val row = if (type == 'W') {
                        val words = c[4].split(' ').map { it.replace(' ', ' ') }.toTypedArray()
                        // Measured as right-to-left runs, the way PageView draws them.
                        val widths = FloatArray(words.size) { val w = words[it]; paint.getRunAdvance(w, 0, w.length, 0, w.length, true, w.length) * CONDENSE }
                        val natural = widths.sum() + gap * (words.size - 1)
                        fullLines.add(natural)
                        Row(line, type, c[3].substringBefore(':').toInt(), words, widths, natural)
                    } else {
                        Row(line, type, c.getOrNull(3)?.toIntOrNull() ?: 0, emptyArray(), FloatArray(0), 0f)
                    }
                    byPage[page].add(row)
                }
            }
            fullLines.sort()
            typicalLine = fullLines[(fullLines.size * 0.5).toInt().coerceAtMost(fullLines.size - 1)]

            // The bismillah is taken from the text of al-Fatiha 1:1, never typed by hand.
            val first = byPage[1].first { it.type == 'W' }
            val end = first.words.indexOfFirst { it.startsWith("۟") }.let { if (it < 0) first.words.size else it }
            bismillah = first.words.copyOfRange(0, end)
            bismillahWidths = first.widths.copyOfRange(0, end)

            surahs(context)
            pages = Array(PAGE_COUNT) { Page(it + 1, juz[it + 1].coerceAtLeast(1), byPage[it + 1]) }
        }
    }
}
