package com.golbarg.reader.ui

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.golbarg.reader.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = BookStore(app)
    private val settingsStore = SettingsStore(app)

    var books by mutableStateOf<List<BookMeta>>(emptyList()); private set
    var settings by mutableStateOf(settingsStore.load()); private set
    var importing by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null)

    var current by mutableStateOf<BookMeta?>(null); private set
    var content by mutableStateOf<BookContent?>(null); private set
    var opening by mutableStateOf(false); private set

    private var saveJob: Job? = null

    init { refresh() }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val l = store.loadAll()
            withContext(Dispatchers.Main) { books = l }
        }
    }

    fun updateSettings(s: ReaderSettings) {
        settings = s
        settingsStore.save(s)
    }

    fun importBook(uri: Uri) {
        if (importing) return
        importing = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val app = getApplication<Application>()
                var name = "book"
                app.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (i >= 0 && c.moveToFirst()) name = c.getString(i) ?: "book"
                }
                val parsed = Importer.parse(app, uri, name)
                val title = name.substringBeforeLast('.').replace('_', ' ').trim().ifEmpty { "کتاب" }
                store.create(parsed, title, name.substringAfterLast('.', "").lowercase())
                val l = store.loadAll()
                withContext(Dispatchers.Main) {
                    books = l
                    message = "کتاب اضافه شد ✨"
                }
            } catch (e: Throwable) {
                withContext(Dispatchers.Main) { message = e.message ?: "خطا در خواندن فایل" }
            } finally {
                withContext(Dispatchers.Main) { importing = false }
            }
        }
    }

    fun open(meta: BookMeta) {
        opening = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val text = store.readText(meta.id)
                withContext(Dispatchers.Main) {
                    current = meta
                    content = BookContent(meta, text)
                }
            } catch (e: Throwable) {
                withContext(Dispatchers.Main) { message = "باز کردن کتاب ممکن نشد" }
            } finally {
                withContext(Dispatchers.Main) { opening = false }
            }
        }
    }

    fun close() {
        saveJob?.cancel()
        current?.let { m -> viewModelScope.launch(Dispatchers.IO) { store.saveMeta(m) } }
        current = null
        content = null
        refresh()
    }

    fun delete(meta: BookMeta) {
        viewModelScope.launch(Dispatchers.IO) {
            store.delete(meta.id)
            val l = store.loadAll()
            withContext(Dispatchers.Main) { books = l }
        }
    }

    private fun mutate(f: (BookMeta) -> BookMeta) {
        val m = current ?: return
        val n = f(m)
        current = n
        content = content?.let { BookContent(n, it.text) }
        scheduleSave()
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(600)
            val m = current ?: return@launch
            withContext(Dispatchers.IO) { store.saveMeta(m) }
        }
    }

    fun setPosition(offset: Int) {
        val m = current ?: return
        if (m.lastOffset == offset) return
        current = m.copy(lastOffset = offset)       // محتوا را دوباره نمی‌سازیم
        scheduleSave()
    }

    // ─── هایلایت و یادداشت ───
    fun addHighlight(start: Int, end: Int, note: String = "") {
        mutate { it.copy(highlights = it.highlights + Highlight(UUID.randomUUID().toString(), start, end, settings.hlColor, note)) }
    }

    fun updateHighlight(id: String, color: Int? = null, note: String? = null) {
        mutate { m ->
            m.copy(highlights = m.highlights.map {
                if (it.id == id) it.copy(colorIdx = color ?: it.colorIdx, note = note ?: it.note) else it
            })
        }
    }

    fun removeHighlight(id: String) {
        mutate { m -> m.copy(highlights = m.highlights.filter { it.id != id }) }
    }

    // ─── فصل‌ها ───
    fun addChapter(title: String, offset: Int, colorIdx: Int) {
        mutate { m ->
            m.copy(chapters = (m.chapters + Chapter(UUID.randomUUID().toString(), title, offset, colorIdx, false))
                .sortedBy { it.offset })
        }
    }

    fun updateChapter(id: String, title: String? = null, colorIdx: Int? = null) {
        mutate { m ->
            m.copy(chapters = m.chapters.map {
                if (it.id == id) it.copy(title = title ?: it.title, colorIdx = colorIdx ?: it.colorIdx) else it
            })
        }
    }

    fun removeChapter(id: String) {
        mutate { m -> m.copy(chapters = m.chapters.filter { it.id != id }) }
    }
}
