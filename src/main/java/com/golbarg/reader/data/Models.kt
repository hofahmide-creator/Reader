package com.golbarg.reader.data

import org.json.JSONArray
import org.json.JSONObject

/** رنگ‌های پاستلی که برای هایلایت و علامت فصل‌ها استفاده می‌شوند. */
val MarkColors: List<Long> = listOf(
    0xFFF472B6, // صورتی
    0xFFFBBF24, // زرد
    0xFF34D399, // نعنایی
    0xFFA78BFA, // یاسی
    0xFF38BDF8, // آبی آسمانی
    0xFFFB923C, // هلویی
    0xFFF43F5E, // گل‌سرخی
    0xFF2DD4BF  // فیروزه‌ای
)

data class Chapter(
    val id: String,
    val title: String,
    val offset: Int,      // موقعیت کاراکتر در متن کل کتاب
    val colorIdx: Int,
    val auto: Boolean
)

data class Highlight(
    val id: String,
    val start: Int,
    val end: Int,
    val colorIdx: Int,
    val note: String
)

/** محدوده‌ی تیتر در متن (برای نمایش پررنگ‌تر و بزرگ‌تر). */
data class Head(val start: Int, val end: Int, val level: Int)

data class BookMeta(
    val id: String,
    val title: String,
    val ext: String,
    val addedAt: Long,
    val charCount: Int,
    val rtl: Boolean,
    val lastOffset: Int = 0,
    val chapters: List<Chapter> = emptyList(),
    val highlights: List<Highlight> = emptyList(),
    val heads: List<Head> = emptyList()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("title", title); put("ext", ext); put("addedAt", addedAt)
        put("charCount", charCount); put("rtl", rtl); put("lastOffset", lastOffset)
        put("chapters", JSONArray().also { a ->
            chapters.forEach { c ->
                a.put(JSONObject().put("id", c.id).put("title", c.title).put("offset", c.offset)
                    .put("color", c.colorIdx).put("auto", c.auto))
            }
        })
        put("highlights", JSONArray().also { a ->
            highlights.forEach { h ->
                a.put(JSONObject().put("id", h.id).put("s", h.start).put("e", h.end)
                    .put("color", h.colorIdx).put("note", h.note))
            }
        })
        put("heads", JSONArray().also { a ->
            heads.forEach { h -> a.put(JSONArray().put(h.start).put(h.end).put(h.level)) }
        })
    }

    companion object {
        fun fromJson(o: JSONObject): BookMeta {
            val ch = o.optJSONArray("chapters") ?: JSONArray()
            val hl = o.optJSONArray("highlights") ?: JSONArray()
            val hd = o.optJSONArray("heads") ?: JSONArray()
            return BookMeta(
                id = o.getString("id"),
                title = o.optString("title", "بدون عنوان"),
                ext = o.optString("ext", ""),
                addedAt = o.optLong("addedAt"),
                charCount = o.optInt("charCount"),
                rtl = o.optBoolean("rtl"),
                lastOffset = o.optInt("lastOffset"),
                chapters = (0 until ch.length()).map {
                    val c = ch.getJSONObject(it)
                    Chapter(c.getString("id"), c.optString("title"), c.optInt("offset"),
                        c.optInt("color"), c.optBoolean("auto"))
                },
                highlights = (0 until hl.length()).map {
                    val h = hl.getJSONObject(it)
                    Highlight(h.getString("id"), h.optInt("s"), h.optInt("e"),
                        h.optInt("color"), h.optString("note"))
                },
                heads = (0 until hd.length()).map {
                    val h = hd.getJSONArray(it)
                    Head(h.getInt(0), h.getInt(1), h.getInt(2))
                }
            )
        }
    }
}
