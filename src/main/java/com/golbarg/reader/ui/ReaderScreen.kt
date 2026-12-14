package com.golbarg.reader.ui

import android.util.TypedValue
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalLayoutDirection
import com.golbarg.reader.data.MarkColors
import com.golbarg.reader.util.fmt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Sheet { NONE, SETTINGS, CHAPTERS, NOTES }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(vm: AppViewModel) {
    val content = vm.content ?: return
    val meta = vm.current ?: return
    val s = vm.settings
    val paper = Papers[s.paper.coerceIn(Papers.indices)]
    val ctx = LocalContext.current
    val density = LocalDensity.current.density
    val fa = meta.rtl

    BackHandler { vm.close() }

    var sheet by remember { mutableStateOf(Sheet.NONE) }
    var noteRange by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var editHighlight by remember { mutableStateOf<String?>(null) }
    var pagination by remember { mutableStateOf<Pagination?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var page by remember { mutableIntStateOf(0) }
    val latestContent by rememberUpdatedState(content)
    val latestOffset by rememberUpdatedState(meta.lastOffset)

    PaperBackground(paper, s.pattern) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val topBarH = 56.dp
            val bottomBarH = 128.dp
            val vPad = 12.dp
            val textH = (maxHeight - topInset - topBarH - bottomBarH - bottomInset - vPad * 2).coerceAtLeast(120.dp)
            val textW = (maxWidth - s.marginDp.dp * 2).coerceAtLeast(120.dp)
            val widthPx = (textW.value * density).toInt()
            val heightPx = (textH.value * density).toInt()

            val st = remember(s.faFont, s.enFont, s.sizeSp, s.weight, s.lineSpacing, s.justify, widthPx, heightPx) {
                PageStyle(ctx, s, density, widthPx, heightPx)
            }
            val styleKey = st.key()

            // صفحه‌بندی در پس‌زمینه؛ با تغییر هر تنظیمی که چیدمان را عوض می‌کند دوباره انجام می‌شود
            LaunchedEffect(styleKey, meta.id) {
                val keepOffset = pagination?.starts?.getOrNull(page) ?: latestOffset
                progress = 0f
                val result = withContext(Dispatchers.Default) {
                    paginate(latestContent, st, { progress = it }, { !isActive() })
                }
                pagination = result
                page = result.pageOfOffset(keepOffset)
            }

            val pg = pagination
            val pageCount = pg?.count ?: 1
            fun goPage(p: Int) {
                val g = pagination ?: return
                page = p.coerceIn(0, g.count - 1)
                vm.setPosition(g.starts[page])
            }

            CompositionLocalProvider(LocalLayoutDirection provides if (fa) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Column(Modifier.fillMaxSize()) {
                    Spacer(Modifier.height(topInset))
                    TopBar(
                        title = meta.title,
                        ink = paper.ink,
                        onBack = { vm.close() },
                        onChapters = { sheet = Sheet.CHAPTERS },
                        onNotes = { sheet = Sheet.NOTES },
                        onSettings = { sheet = Sheet.SETTINGS }
                    )

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(textH + vPad * 2)
                            .padding(horizontal = s.marginDp.dp, vertical = vPad)
                    ) {
                        if (pg != null) {
                            val pageStart = pg.starts[page.coerceIn(0, pg.count - 1)]
                            val pageEnd = pg.endOf(page.coerceIn(0, pg.count - 1), content.text.length)
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { c -> ReaderTextView(c) },
                                update = { tv ->
                                    val key = "$pageStart|$styleKey"
                                    if (tv.boundKey != key) {
                                        val pt = content.buildPage(pageStart, pageEnd, st)
                                        tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, st.sizePx)
                                        tv.setLineSpacing(0f, s.lineSpacing)
                                        tv.typeface = st.faNormal
                                        tv.justificationMode =
                                            if (s.justify) android.text.Layout.JUSTIFICATION_MODE_INTER_WORD
                                            else android.text.Layout.JUSTIFICATION_MODE_NONE
                                        tv.setPadding(0, 0, 0, 0)
                                        tv.text = pt.text
                                        tv.pageStart = pageStart
                                        tv.prefixLen = pt.prefixLen
                                        tv.boundKey = key
                                    }
                                    tv.setTextColor(paper.ink.toArgb())
                                    tv.highlightColor = (MarkColors[s.hlColor.coerceIn(MarkColors.indices)].toInt() and 0x00FFFFFF) or 0x66000000
                                    tv.highlights = meta.highlights
                                        .filter { it.end > pageStart && it.start < pageEnd }
                                        .map { h ->
                                            HlSpan(
                                                h.id,
                                                maxOf(h.start, pageStart) - pageStart + tv.prefixLen,
                                                minOf(h.end, pageEnd) - pageStart + tv.prefixLen,
                                                MarkColors[h.colorIdx.coerceIn(MarkColors.indices)].toInt(),
                                                h.note.isNotBlank()
                                            )
                                        }
                                    tv.onAction = { kind, a, b ->
                                        if (kind == ACTION_HIGHLIGHT) vm.addHighlight(a, b)
                                        else noteRange = a to b
                                    }
                                    tv.onTapHighlight = { id -> editHighlight = id }
                                    tv.onSwipe = { dir ->
                                        // dir = +1 یعنی انگشت به چپ کشیده شد
                                        val next = if (fa) dir < 0 else dir > 0
                                        goPage(if (next) page + 1 else page - 1)
                                    }
                                    tv.onTapPlain = { fx ->
                                        if (fx < 0.25f) goPage(if (fa) page + 1 else page - 1)
                                        else if (fx > 0.75f) goPage(if (fa) page - 1 else page + 1)
                                    }
                                }
                            )
                        }
                    }

                    BottomBar(
                        page = page,
                        pageCount = pageCount,
                        ready = pg != null,
                        ink = paper.ink,
                        fa = fa,
                        chapterMarks = pg?.let { g -> meta.chapters.map { g.pageOfOffset(it.offset) to it.colorIdx } } ?: emptyList(),
                        onPrev = { goPage(page - 1) },
                        onNext = { goPage(page + 1) },
                        onSeek = { goPage(it) }
                    )
                }
            }

            if (pg == null) {
                Box(Modifier.fillMaxSize().background(paper.bg.copy(alpha = 0.85f)), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(progress = { progress.coerceIn(0.02f, 1f) }, color = Rose)
                        Spacer(Modifier.height(12.dp))
                        Text("در حال صفحه‌بندی کتاب…", color = paper.ink, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    // ─── برگه‌ها و دیالوگ‌ها ───
    if (sheet != Sheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { sheet = Sheet.NONE },
            containerColor = Color(0xFFFFFAFC),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                when (sheet) {
                    Sheet.SETTINGS -> SettingsSheet(s) { vm.updateSettings(it) }
                    Sheet.CHAPTERS -> ChaptersSheet(
                        vm = vm, meta = meta, pagination = pagination, currentPage = page,
                        onJump = { off ->
                            pagination?.let { g -> page = g.pageOfOffset(off); vm.setPosition(g.starts[page]) }
                            sheet = Sheet.NONE
                        }
                    )
                    Sheet.NOTES -> NotesSheet(
                        vm = vm, meta = meta,
                        onJump = { off ->
                            pagination?.let { g -> page = g.pageOfOffset(off); vm.setPosition(g.starts[page]) }
                            sheet = Sheet.NONE
                        }
                    )
                    Sheet.NONE -> {}
                }
            }
        }
    }

    noteRange?.let { (a, b) ->
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            NoteDialog(
                title = "یادداشت جدید",
                initial = "",
                quote = content.text.substring(a.coerceIn(0, content.text.length), b.coerceIn(0, content.text.length)),
                onDismiss = { noteRange = null },
                onSave = { text -> vm.addHighlight(a, b, text); noteRange = null },
                onDelete = null
            )
        }
    }

    editHighlight?.let { id ->
        val h = meta.highlights.firstOrNull { it.id == id }
        if (h == null) editHighlight = null
        else CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            NoteDialog(
                title = "ویرایش هایلایت",
                initial = h.note,
                quote = content.text.substring(h.start.coerceIn(0, content.text.length), h.end.coerceIn(0, content.text.length)),
                colorIdx = h.colorIdx,
                onColor = { vm.updateHighlight(id, color = it) },
                onDismiss = { editHighlight = null },
                onSave = { text -> vm.updateHighlight(id, note = text); editHighlight = null },
                onDelete = { vm.removeHighlight(id); editHighlight = null }
            )
        }
    }
}

private fun kotlinx.coroutines.CoroutineScope.isActive() = this.coroutineContext[kotlinx.coroutines.Job]?.isActive ?: true

@Composable
private fun TopBar(
    title: String, ink: Color,
    onBack: () -> Unit, onChapters: () -> Unit, onNotes: () -> Unit, onSettings: () -> Unit
) {
    Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت", tint = ink) }
        Text(
            title, Modifier.weight(1f), color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium
        )
        IconButton(onClick = onChapters) { Icon(Icons.Filled.Bookmarks, "فصل‌ها", tint = Rose) }
        IconButton(onClick = onNotes) { Icon(Icons.Filled.EditNote, "یادداشت‌ها", tint = Rose) }
        IconButton(onClick = onSettings) { Icon(Icons.Filled.TextFields, "تنظیمات", tint = Rose) }
    }
}

@Composable
private fun BottomBar(
    page: Int, pageCount: Int, ready: Boolean, ink: Color, fa: Boolean,
    chapterMarks: List<Pair<Int, Int>>,
    onPrev: () -> Unit, onNext: () -> Unit, onSeek: (Int) -> Unit
) {
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(Modifier.fillMaxWidth().height(128.dp + bottomInset).padding(horizontal = 16.dp)) {
        ProgressTrack(page, pageCount, chapterMarks, ink, fa, onSeek)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(
                onClick = onPrev, enabled = ready && page > 0,
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = BlushDeep, contentColor = Rose)
            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "صفحه‌ی قبل") }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (ready) "صفحه ${(page + 1).fmt(fa)} از ${pageCount.fmt(fa)}" else "…",
                    color = ink, style = MaterialTheme.typography.labelLarge
                )
                if (ready && pageCount > 0) {
                    Text(
                        "${(((page + 1) * 100f) / pageCount).toInt().fmt(fa)}٪",
                        color = ink.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            FilledTonalIconButton(
                onClick = onNext, enabled = ready && page < pageCount - 1,
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = BlushDeep, contentColor = Rose)
            ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "صفحه‌ی بعد") }
        }
    }
}

/** نوار پیشرفت کتاب با علامت‌های رنگی فصل‌ها. */
@Composable
private fun ProgressTrack(
    page: Int, count: Int, marks: List<Pair<Int, Int>>, ink: Color, fa: Boolean, onSeek: (Int) -> Unit
) {
    var widthPx by remember { mutableIntStateOf(1) }
    fun pageAt(x: Float): Int {
        if (count <= 1) return 0
        var f = (x / widthPx).coerceIn(0f, 1f)
        if (fa) f = 1f - f
        return kotlin.math.round(f * (count - 1)).toInt()
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .pointerInput(count, fa) { detectTapGestures { onSeek(pageAt(it.x)) } }
            .pointerInput(count, fa) { detectHorizontalDragGestures { change, _ -> onSeek(pageAt(change.position.x)) } }
    ) {
        widthPx = size.width.toInt().coerceAtLeast(1)
        val pad = 10.dp.toPx()
        val cy = size.height / 2
        val w = size.width - pad * 2
        fun xOf(p: Int): Float {
            var f = if (count <= 1) 0f else p.toFloat() / (count - 1)
            if (fa) f = 1f - f
            return pad + f * w
        }
        val th = 6.dp.toPx()
        // مسیر
        drawRoundRect(ink.copy(alpha = 0.14f), Offset(pad, cy - th / 2), Size(w, th), CornerRadius(th / 2))
        // بخش خوانده‌شده
        val x0 = xOf(0)
        val x1 = xOf(page)
        drawLine(Rose, Offset(x0, cy), Offset(x1, cy), th, StrokeCap.Round)
        // علامت فصل‌ها
        marks.forEach { (p, ci) ->
            val x = xOf(p)
            val c = Color(MarkColors[ci.coerceIn(MarkColors.indices)])
            drawRoundRect(
                c, Offset(x - 2.5.dp.toPx(), cy - 13.dp.toPx()), Size(5.dp.toPx(), 26.dp.toPx()), CornerRadius(3.dp.toPx())
            )
        }
        // دسته
        drawCircle(Color.White, 11.dp.toPx(), Offset(x1, cy))
        drawCircle(Rose, 11.dp.toPx(), Offset(x1, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
    }
}
