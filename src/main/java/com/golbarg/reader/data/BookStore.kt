package com.golbarg.reader.data

import android.content.Context
import com.golbarg.reader.util.looksRtl
import org.json.JSONObject
import java.io.File
import java.util.UUID

class BookStore(context: Context) {
    private val root = File(context.filesDir, "books").apply { mkdirs() }

    private fun dir(id: String) = File(root, id)

    fun loadAll(): List<BookMeta> =
        (root.listFiles() ?: emptyArray()).mapNotNull { d ->
            val f = File(d, "meta.json")
            if (!f.exists()) null
            else try { BookMeta.fromJson(JSONObject(f.readText())) } catch (e: Exception) { null }
        }.sortedByDescending { it.addedAt }

    fun saveMeta(meta: BookMeta) {
        val d = dir(meta.id).apply { mkdirs() }
        val tmp = File(d, "meta.json.tmp")
        tmp.writeText(meta.toJson().toString())
        tmp.renameTo(File(d, "meta.json"))
    }

    fun readText(id: String): String = File(dir(id), "text.txt").readText()

    fun create(parsed: ParsedBook, title: String, ext: String): BookMeta {
        val id = UUID.randomUUID().toString()
        val d = dir(id).apply { mkdirs() }
        File(d, "text.txt").writeText(parsed.text)
        val chapters = parsed.chapters.mapIndexed { i, (t, off) ->
            Chapter(UUID.randomUUID().toString(), t, off, i % MarkColors.size, true)
        }
        val meta = BookMeta(
            id = id,
            title = title,
            ext = ext,
            addedAt = System.currentTimeMillis(),
            charCount = parsed.text.length,
            rtl = looksRtl(parsed.text),
            chapters = chapters,
            heads = parsed.heads
        )
        saveMeta(meta)
        return meta
    }

    fun delete(id: String) {
        dir(id).deleteRecursively()
    }
}
