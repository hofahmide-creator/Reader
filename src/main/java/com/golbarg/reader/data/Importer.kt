package com.golbarg.reader.data

import android.content.Context
import android.net.Uri
import android.util.Xml
import com.golbarg.reader.util.normalizePersian
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineNode
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.util.zip.ZipInputStream

class ParsedBook(
    val text: String,
    val heads: List<Head>,
    val chapters: List<Pair<String, Int>>   // عنوان، موقعیت
)

/** پاراگراف‌ها را جمع می‌کند و در پایان متن نهایی (جداشده با \n) را می‌سازد. */
private class TextBuilder {
    val paras = ArrayList<String>()
    val levels = ArrayList<Int>()

    fun add(raw: String, level: Int = 0): Int {
        val t = normalizePersian(raw).replace(Regex("\\s+"), " ").trim()
        if (t.isEmpty()) return paras.size - 1
        paras.add(t); levels.add(level)
        return paras.size - 1
    }

    fun lastEndsSentence(): Boolean {
        if (paras.isEmpty()) return true
        if (levels.last() > 0) return true
        return endsSentence(paras.last())
    }

    fun appendToLast(raw: String) {
        val t = normalizePersian(raw).replace(Regex("\\s+"), " ").trim()
        if (t.isEmpty() || paras.isEmpty()) return
        paras[paras.size - 1] = paras.last() + " " + t
    }

    fun finish(extraChapters: List<Pair<String, Int>>): ParsedBook {
        val starts = IntArray(paras.size)
        val sb = StringBuilder()
        val heads = ArrayList<Head>()
        for (i in paras.indices) {
            if (i > 0) sb.append('\n')
            starts[i] = sb.length
            sb.append(paras[i])
            if (levels[i] > 0) heads.add(Head(starts[i], sb.length, levels[i]))
        }
        val chapters = ArrayList<Pair<String, Int>>()
        for ((title, paraIdx) in extraChapters) {
            if (paraIdx in starts.indices) chapters.add(title to starts[paraIdx])
        }
        if (chapters.isEmpty()) {
            for (h in heads) if (h.level <= 2) chapters.add(sb.substring(h.start, minOf(h.end, h.start + 70)) to h.start)
        }
        if (chapters.isEmpty()) {
            val rx = Regex("^(فصل|بخش|گفتار|Chapter|CHAPTER|Part|PART|Section)\\s+\\S.{0,60}$")
            val rx2 = Regex("^(مقدمه|پیشگفتار|دیباچه|Preface|Introduction|Prologue|Epilogue)\\s*$")
            for (i in paras.indices) {
                val p = paras[i]
                if (p.length <= 70 && (rx.matches(p) || rx2.matches(p))) chapters.add(p to starts[i])
            }
        }
        return ParsedBook(sb.toString(), heads, chapters.distinctBy { it.second }.take(400))
    }
}

private fun endsSentence(s: String): Boolean {
    val c = s.trimEnd().lastOrNull() ?: return true
    return c in ".!?؟۔:;»\"”…)"
}

object Importer {

    fun parse(context: Context, uri: Uri, name: String): ParsedBook {
        val ext = name.substringAfterLast('.', "").lowercase()
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("فایل باز نشد")
        input.use {
            val result = when (ext) {
                "pdf" -> parsePdf(context, it)
                "docx" -> parseDocx(it)
                "txt" -> parseTxt(it)
                "doc" -> throw IllegalStateException("فرمت قدیمی doc پشتیبانی نمی‌شود. فایل را در ورد با «Save As» به docx ذخیره کنید.")
                else -> throw IllegalStateException("فرمت فایل پشتیبانی نمی‌شود (pdf، docx، txt)")
            }
            if (result.text.isBlank()) {
                throw IllegalStateException(
                    if (ext == "pdf") "متنی در این PDF پیدا نشد. احتمالاً اسکن‌شده (تصویری) است."
                    else "فایل متنی ندارد."
                )
            }
            return result
        }
    }

    // ───────────────────────── TXT ─────────────────────────
    private fun parseTxt(input: InputStream): ParsedBook {
        val tb = TextBuilder()
        input.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { tb.add(it) }
        }
        return tb.finish(emptyList())
    }

    // ───────────────────────── DOCX ─────────────────────────
    private fun parseDocx(input: InputStream): ParsedBook {
        val zis = ZipInputStream(input)
        var entry = zis.nextEntry
        while (entry != null && entry.name != "word/document.xml") entry = zis.nextEntry
        if (entry == null) throw IllegalStateException("ساختار docx معتبر نیست")

        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(zis, null)

        val tb = TextBuilder()
        val cur = StringBuilder()
        var level = 0
        var inT = false
        val headRx = Regex("(?i)^heading\\s*([1-9])$")

        fun attrVal(): String? {
            for (i in 0 until parser.attributeCount) {
                if (parser.getAttributeName(i).endsWith("val")) return parser.getAttributeValue(i)
            }
            return null
        }

        var ev = parser.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (parser.name.substringAfter(':')) {
                    "p" -> { cur.setLength(0); level = 0 }
                    "pStyle" -> {
                        val v = attrVal() ?: ""
                        val m = headRx.find(v)
                        level = when {
                            m != null -> m.groupValues[1].toInt().coerceAtMost(3)
                            v.equals("Title", true) -> 1
                            v.equals("Subtitle", true) -> 2
                            else -> level
                        }
                    }
                    "outlineLvl" -> {
                        val n = attrVal()?.toIntOrNull()
                        if (n != null && n in 0..2 && level == 0) level = n + 1
                    }
                    "t" -> inT = true
                    "tab", "br", "cr" -> cur.append(' ')
                }
                XmlPullParser.TEXT -> if (inT) cur.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name.substringAfter(':')) {
                    "t" -> inT = false
                    "p" -> {
                        val s = cur.toString()
                        // تیتر خیلی بلند احتمالاً تیتر واقعی نیست
                        tb.add(s, if (level > 0 && s.length <= 120) level else 0)
                        cur.setLength(0)
                    }
                }
            }
            ev = parser.next()
        }
        return tb.finish(emptyList())
    }

    // ───────────────────────── PDF ─────────────────────────
    private fun parsePdf(context: Context, input: InputStream): ParsedBook {
        PDFBoxResourceLoader.init(context.applicationContext)
        val doc = PDDocument.load(input)
        try {
            val pageCount = doc.numberOfPages
            val stripper = PDFTextStripper()
            stripper.setSortByPosition(true)
            stripper.setParagraphEnd("\n\n")
            val tb = TextBuilder()
            val pageToPara = IntArray(pageCount) { -1 }

            for (p in 0 until pageCount) {
                stripper.setStartPage(p + 1)
                stripper.setEndPage(p + 1)
                val raw = try { stripper.getText(doc) } catch (e: Exception) { "" }
                val paras = reflow(raw)
                if (paras.isEmpty()) continue
                var first = true
                for (para in paras) {
                    if (first && !tb.lastEndsSentence()) {
                        tb.appendToLast(para)
                        pageToPara[p] = tb.paras.size - 1
                    } else {
                        val idx = tb.add(para)
                        if (first) pageToPara[p] = idx
                    }
                    first = false
                }
            }

            // فهرست (bookmark) خود PDF
            val chapters = ArrayList<Pair<String, Int>>()
            try {
                val outline = doc.documentCatalog.documentOutline
                if (outline != null) {
                    fun walk(node: PDOutlineNode, depth: Int) {
                        var item: PDOutlineItem? = node.firstChild
                        while (item != null && chapters.size < 400) {
                            val title = normalizePersian(item.title ?: "").trim()
                            val page = try { item.findDestinationPage(doc) } catch (e: Exception) { null }
                            if (page != null && title.isNotEmpty()) {
                                val pi = doc.pages.indexOf(page)
                                var k = pi
                                while (k in 0 until pageCount && pageToPara[k] < 0) k++
                                if (k in 0 until pageCount) chapters.add(title.take(70) to pageToPara[k])
                            }
                            if (depth < 1) walk(item, depth + 1)
                            item = item.nextSibling
                        }
                    }
                    walk(outline, 0)
                }
            } catch (e: Exception) { /* بدون فهرست ادامه می‌دهیم */ }

            return tb.finish(chapters)
        } finally {
            try { doc.close() } catch (_: Exception) {}
        }
    }

    /** متن خام یک صفحه‌ی PDF را به پاراگراف‌های روان تبدیل می‌کند. */
    private fun reflow(raw: String): List<String> {
        val lines = raw.replace("\r", "").split('\n').map { it.trim() }
        val maxLen = lines.maxOfOrNull { it.length } ?: 0
        val pageNum = Regex("^[0-9۰-۹٠-٩]{1,4}$")
        val out = ArrayList<String>()
        val cur = StringBuilder()
        fun flush() {
            if (cur.isNotBlank()) out.add(cur.toString())
            cur.setLength(0)
        }
        var lastLineLen = 0
        for (line in lines) {
            if (line.isEmpty()) { flush(); lastLineLen = 0; continue }
            if (pageNum.matches(line)) continue
            // انتهای جمله و خط قبلی کوتاه => پاراگراف تازه
            if (cur.isNotEmpty() && endsSentence(cur.toString()) && lastLineLen < maxLen * 0.7) {
                flush()
            }
            if (cur.isEmpty()) {
                cur.append(line)
            } else if (cur.endsWith("-") && line.firstOrNull()?.isLowerCase() == true) {
                cur.setLength(cur.length - 1); cur.append(line)
            } else {
                cur.append(' ').append(line)
            }
            lastLineLen = line.length
        }
        flush()
        return out
    }
}
