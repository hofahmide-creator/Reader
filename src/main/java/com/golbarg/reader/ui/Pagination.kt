package com.golbarg.reader.ui

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.AlignmentSpan
import android.text.style.LeadingMarginSpan
import android.text.style.MetricAffectingSpan
import android.text.style.RelativeSizeSpan
import com.golbarg.reader.data.BookMeta
import com.golbarg.reader.data.ReaderSettings
import com.golbarg.reader.util.isArabicScript
import com.golbarg.reader.util.isLatinLetter

/** اسپن فونت؛ هر تکه‌ی فارسی/انگلیسی فونت خودش را می‌گیرد. */
class FontSpan(private val tf: Typeface) : MetricAffectingSpan() {
    override fun updateDrawState(ds: TextPaint) { ds.typeface = tf }
    override fun updateMeasureState(ds: TextPaint) { ds.typeface = tf }
}

/** همه‌ی چیزهایی که روی چیدمان صفحه اثر می‌گذارند. */
class PageStyle(
    val context: Context,
    val s: ReaderSettings,
    val density: Float,
    val widthPx: Int,
    val heightPx: Int
) {
    val sizePx: Float = s.sizeSp * density
    val indentPx: Int = (sizePx * 1.4f).toInt()
    val faNormal: Typeface = loadTypeface(context, PersianFonts[s.faFont.coerceIn(PersianFonts.indices)], s.weight)
    val enNormal: Typeface = loadTypeface(context, EnglishFonts[s.enFont.coerceIn(EnglishFonts.indices)], s.weight)
    val faBold: Typeface = loadTypeface(context, PersianFonts[s.faFont.coerceIn(PersianFonts.indices)], 2)
    val enBold: Typeface = loadTypeface(context, EnglishFonts[s.enFont.coerceIn(EnglishFonts.indices)], 2)

    fun key(): String = "${s.faFont}|${s.enFont}|${s.sizeSp}|${s.weight}|${s.lineSpacing}|${s.justify}|$widthPx|$heightPx"
}

/** متن یک صفحه آماده‌ی نمایش (و اندازه‌ی پیشوندی که برای جهت‌دهی اضافه شده). */
class PageText(val text: Spannable, val prefixLen: Int)

class BookContent(val meta: BookMeta, val text: String) {
    /** ابتدای هر پاراگراف */
    val paraStarts: IntArray

    init {
        val l = ArrayList<Int>()
        l.add(0)
        for (i in text.indices) if (text[i] == '\n' && i + 1 <= text.length) l.add(i + 1)
        paraStarts = l.toIntArray()
    }

    private fun paraIndexOf(offset: Int): Int {
        var lo = 0
        var hi = paraStarts.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (paraStarts[mid] <= offset) lo = mid else hi = mid - 1
        }
        return lo
    }

    private fun paraEnd(p: Int): Int =
        if (p + 1 < paraStarts.size) paraStarts[p + 1] - 1 else text.length   // بدون \n

    private fun headLevel(start: Int): Int {
        val heads = meta.heads
        var lo = 0
        var hi = heads.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val h = heads[mid]
            when {
                h.start == start -> return h.level
                h.start < start -> lo = mid + 1
                else -> hi = mid - 1
            }
        }
        return 0
    }

    /** ساخت متن اسپن‌دار برای بازه‌ی [start, end) از کل کتاب. */
    fun buildPage(start: Int, end: Int, st: PageStyle): PageText {
        val e = end.coerceAtMost(text.length)
        val firstPara = paraIndexOf(start)
        val startsMid = start != paraStarts[firstPara]
        val rtlPara = isParaRtl(firstPara)
        val prefix = if (startsMid) (if (rtlPara) "‏" else "‎") else ""
        val sb = SpannableStringBuilder()
        sb.append(prefix)
        sb.append(text, start, e)
        val pre = prefix.length

        var p = firstPara
        while (p < paraStarts.size && paraStarts[p] < e) {
            val ps = paraStarts[p]
            val pe = paraEnd(p)
            val segS = maxOf(ps, start)
            val segE = minOf(pe, e)
            val level = headLevel(ps)
            val a = segS - start + pre
            val b = segE - start + pre
            val paraSpanEnd = minOf(pe + 1, e) - start + pre   // شامل \n
            if (b > a) {
                applyFonts(sb, a, b, level > 0, st, rtlPara = isParaRtl(p))
            }
            if (level > 0) {
                if (b > a) {
                    val scale = when (level) { 1 -> 1.35f; 2 -> 1.2f; else -> 1.08f }
                    sb.setSpan(RelativeSizeSpan(scale), a, b, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                if (ps >= start && paraSpanEnd > a) {
                    sb.setSpan(
                        AlignmentSpan.Standard(Layout.Alignment.ALIGN_CENTER),
                        a, paraSpanEnd.coerceAtMost(sb.length), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            } else if (ps >= start && paraSpanEnd > a) {
                sb.setSpan(
                    LeadingMarginSpan.Standard(st.indentPx, 0),
                    a, paraSpanEnd.coerceAtMost(sb.length), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            p++
        }
        return PageText(sb, pre)
    }

    private val rtlCache = HashMap<Int, Boolean>()
    private fun isParaRtl(p: Int): Boolean = rtlCache.getOrPut(p) {
        val s = paraStarts[p]
        val e = minOf(paraEnd(p), s + 200)
        var fa = 0
        var en = 0
        for (i in s until e) {
            val c = text[i]
            if (isArabicScript(c)) fa++ else if (isLatinLetter(c)) en++
        }
        fa >= en && (fa > 0 || meta.rtl)
    }

    private fun applyFonts(sb: SpannableStringBuilder, a: Int, b: Int, bold: Boolean, st: PageStyle, rtlPara: Boolean) {
        val fa = if (bold) st.faBold else st.faNormal
        val en = if (bold) st.enBold else st.enNormal
        var runStart = a
        var runIsFa = rtlPara
        var started = false
        for (i in a until b) {
            val c = sb[i]
            val kind = when {
                isArabicScript(c) -> 1
                isLatinLetter(c) -> 2
                else -> 0
            }
            if (kind == 0) continue
            val isFa = kind == 1
            if (!started) { runIsFa = isFa; started = true; continue }
            if (isFa != runIsFa) {
                sb.setSpan(FontSpan(if (runIsFa) fa else en), runStart, i, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                runStart = i
                runIsFa = isFa
            }
        }
        sb.setSpan(FontSpan(if (runIsFa) fa else en), runStart, b, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

fun newPaint(st: PageStyle): TextPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
    textSize = st.sizePx
    typeface = if (st.s.faFont >= 0) st.faNormal else st.enNormal
}

/** همان چیدمانی که TextView داخلی می‌سازد؛ برای اندازه‌گیری و نمایش یکسان. */
fun makeLayout(text: CharSequence, st: PageStyle): StaticLayout {
    val b = StaticLayout.Builder.obtain(text, 0, text.length, newPaint(st), st.widthPx)
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(0f, st.s.lineSpacing)
        .setIncludePad(false)
        .setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE)
        .setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE)
        .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
    if (Build.VERSION.SDK_INT >= 28) b.setUseLineSpacingFromFallbacks(true)
    if (st.s.justify) b.setJustificationMode(Layout.JUSTIFICATION_MODE_INTER_WORD)
    return b.build()
}

/** نتیجه‌ی صفحه‌بندی: ابتدای هر صفحه به‌صورت موقعیت کاراکتر. */
class Pagination(val starts: IntArray, val key: String) {
    val count: Int get() = starts.size
    fun endOf(page: Int, total: Int): Int = if (page + 1 < starts.size) starts[page + 1] else total

    fun pageOfOffset(offset: Int): Int {
        var lo = 0
        var hi = starts.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (starts[mid] <= offset) lo = mid else hi = mid - 1
        }
        return lo
    }
}

/**
 * صفحه‌بندی: هر صفحه با همان تابع buildPage و makeLayout ساخته می‌شود که نمایش از آن‌ها استفاده می‌کند،
 * پس تعداد خطوط هر صفحه دقیقاً با چیزی که کاربر می‌بیند یکی است.
 * باید در رشته‌ی پس‌زمینه صدا زده شود.
 */
fun paginate(content: BookContent, st: PageStyle, onProgress: (Float) -> Unit, isCancelled: () -> Boolean): Pagination {
    val total = content.text.length
    val starts = ArrayList<Int>()
    val avail = (st.heightPx - (st.sizePx * 0.6f)).toInt().coerceAtLeast(st.sizePx.toInt() * 2)
    var start = 0
    var estimate = ((st.widthPx / (st.sizePx * 0.45f)) * (avail / (st.sizePx * st.s.lineSpacing * 1.2f))).toInt()
        .coerceIn(300, 20000)

    while (start < total) {
        if (isCancelled()) return Pagination(intArrayOf(0), st.key())
        starts.add(start)
        var chunk = (estimate * 1.6f).toInt()
        var pageEnd: Int
        while (true) {
            val chunkEnd = minOf(total, start + chunk)
            val pt = content.buildPage(start, chunkEnd, st)
            val layout = makeLayout(pt.text, st)
            val lines = layout.lineCount
            val lastBottom = layout.getLineBottom(lines - 1)
            if (chunkEnd >= total && lastBottom <= avail) {
                pageEnd = total
                break
            }
            if (lastBottom <= avail) {       // قطعه برای پر کردن صفحه کافی نبود
                chunk *= 2
                continue
            }
            var line = layout.getLineForVertical(avail)
            while (line > 0 && layout.getLineBottom(line) > avail) line--
            val endInPage = layout.getLineEnd(line)
            pageEnd = start + (endInPage - pt.prefixLen).coerceAtLeast(1)
            break
        }
        if (pageEnd <= start) pageEnd = minOf(total, start + 1)
        estimate = (pageEnd - start).coerceAtLeast(200)
        start = pageEnd
        if (starts.size % 20 == 0) onProgress(start.toFloat() / total)
    }
    if (starts.isEmpty()) starts.add(0)
    onProgress(1f)
    return Pagination(starts.toIntArray(), st.key())
}
