package com.golbarg.reader.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.golbarg.reader.data.BookMeta
import com.golbarg.reader.data.MarkColors
import com.golbarg.reader.data.ReaderSettings
import com.golbarg.reader.util.fmt

// ───────────────────────── اجزای مشترک ─────────────────────────

@Composable
fun ColorDots(selected: Int, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MarkColors.forEachIndexed { i, c ->
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .clickable { onPick(i) },
                contentAlignment = Alignment.Center
            ) {
                if (i == selected) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = Plum, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun Chips(items: List<String>, selected: Int, onPick: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.forEachIndexed { i, t ->
            FilterChip(
                selected = i == selected, onClick = { onPick(i) }, label = { Text(t) },
                shape = RoundedCornerShape(16.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Rose, selectedLabelColor = Color.White,
                    containerColor = Color.White, labelColor = Plum
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true, selected = i == selected,
                    borderColor = BlushDeep, selectedBorderColor = Rose
                )
            )
        }
    }
}

// ───────────────────────── تنظیمات ظاهر ─────────────────────────

@Composable
fun SettingsSheet(s: ReaderSettings, onChange: (ReaderSettings) -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp)
    ) {
        Text("ظاهر کتاب", style = MaterialTheme.typography.titleLarge, color = Plum)

        Label("فونت فارسی")
        Chips(PersianFonts.map { it.label }, s.faFont) { onChange(s.copy(faFont = it)) }

        Label("فونت انگلیسی")
        Chips(EnglishFonts.map { it.label }, s.enFont) { onChange(s.copy(enFont = it)) }

        Label("اندازه‌ی متن: ${s.sizeSp.toInt().fmt(true)}")
        Slider(
            value = s.sizeSp, onValueChange = { onChange(s.copy(sizeSp = Math.round(it).toFloat())) },
            valueRange = 12f..34f,
            colors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Rose, inactiveTrackColor = BlushDeep)
        )

        Label("ضخامت متن")
        Chips(listOf("سبک", "معمولی", "ضخیم"), s.weight) { onChange(s.copy(weight = it)) }

        Label("فاصله‌ی خطوط")
        Slider(
            value = s.lineSpacing, onValueChange = { onChange(s.copy(lineSpacing = (Math.round(it * 10) / 10f))) },
            valueRange = 1.2f..2.4f,
            colors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Rose, inactiveTrackColor = BlushDeep)
        )

        Label("حاشیه‌ی صفحه")
        Slider(
            value = s.marginDp.toFloat(), onValueChange = { onChange(s.copy(marginDp = Math.round(it))) },
            valueRange = 8f..48f,
            colors = SliderDefaults.colors(thumbColor = Rose, activeTrackColor = Rose, inactiveTrackColor = BlushDeep)
        )

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("تراز دو طرف (justify)", Modifier.weight(1f), color = Plum)
            Switch(
                checked = s.justify, onCheckedChange = { onChange(s.copy(justify = it)) },
                colors = SwitchDefaults.colors(checkedTrackColor = Rose)
            )
        }

        Label("رنگ کاغذ")
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Papers.forEachIndexed { i, p ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.bg)
                            .border(
                                if (i == s.paper) 3.dp else 1.dp,
                                if (i == s.paper) Rose else Color(0xFFE9B7CD),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onChange(s.copy(paper = i)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Aa", color = p.ink, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        p.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (i == s.paper) Rose else PlumSoft
                    )
                }
            }
        }

        Label("طرح کاغذ")
        Chips(PatternNames, s.pattern) { onChange(s.copy(pattern = it)) }

        Label("رنگ هایلایت")
        ColorDots(s.hlColor) { onChange(s.copy(hlColor = it)) }
    }
}

// ───────────────────────── فصل‌ها ─────────────────────────

@Composable
fun ChaptersSheet(
    vm: AppViewModel, meta: BookMeta, pagination: Pagination?, currentPage: Int, onJump: (Int) -> Unit
) {
    var newTitle by remember { mutableStateOf("") }
    var newColor by remember { mutableIntStateOf(0) }
    val curOffset = pagination?.starts?.getOrNull(currentPage) ?: meta.lastOffset

    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
        Text("فصل‌ها", style = MaterialTheme.typography.titleLarge, color = Plum)
        Spacer(Modifier.height(10.dp))

        // افزودن علامت در صفحه‌ی فعلی
        Surface(shape = RoundedCornerShape(20.dp), color = BlushDeep.copy(alpha = 0.5f)) {
            Column(Modifier.padding(14.dp)) {
                Text("علامت‌گذاری صفحه‌ی ${(currentPage + 1).fmt(true)}", style = MaterialTheme.typography.labelLarge, color = Plum)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newTitle, onValueChange = { newTitle = it },
                    placeholder = { Text("نام فصل") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.height(8.dp))
                ColorDots(newColor) { newColor = it }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val t = newTitle.trim().ifEmpty { "فصل ${(meta.chapters.size + 1).fmt(true)}" }
                        vm.addChapter(t, curOffset, newColor)
                        newTitle = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Rose),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("افزودن علامت") }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (meta.chapters.isEmpty()) {
            Text("هنوز فصلی ثبت نشده.", color = PlumSoft, modifier = Modifier.padding(8.dp))
        } else {
            Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState())) {
                meta.chapters.sortedBy { it.offset }.forEach { ch ->
                    val pageNo = (pagination?.pageOfOffset(ch.offset) ?: 0) + 1
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onJump(ch.offset) }.padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape).background(Color(MarkColors[ch.colorIdx.coerceIn(MarkColors.indices)]))
                                .clickable { vm.updateChapter(ch.id, colorIdx = (ch.colorIdx + 1) % MarkColors.size) }
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(ch.title, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis, color = Plum)
                        Text("ص ${pageNo.fmt(true)}", color = PlumSoft, style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = { vm.removeChapter(ch.id) }) {
                            Icon(Icons.Filled.Delete, "حذف", tint = PlumSoft)
                        }
                    }
                }
            }
            Text("برای تغییر رنگ، روی دایره‌ی رنگی بزن.", style = MaterialTheme.typography.labelSmall, color = PlumSoft)
        }
    }
}

// ───────────────────────── هایلایت‌ها و یادداشت‌ها ─────────────────────────

@Composable
fun NotesSheet(vm: AppViewModel, meta: BookMeta, onJump: (Int) -> Unit) {
    val text = vm.content?.text ?: ""
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
        Text("هایلایت‌ها و یادداشت‌ها", style = MaterialTheme.typography.titleLarge, color = Plum)
        Spacer(Modifier.height(10.dp))
        if (meta.highlights.isEmpty()) {
            Text(
                "متن را با انگشت انتخاب کن و «هایلایت» یا «یادداشت» را بزن.",
                color = PlumSoft, modifier = Modifier.padding(8.dp)
            )
        } else {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                meta.highlights.sortedBy { it.start }.forEach { h ->
                    val q = text.substring(h.start.coerceIn(0, text.length), h.end.coerceIn(0, text.length)).take(140)
                    val c = Color(MarkColors[h.colorIdx.coerceIn(MarkColors.indices)])
                    Surface(
                        shape = RoundedCornerShape(18.dp), color = Color.White,
                        border = BorderStroke(1.dp, BlushDeep),
                        modifier = Modifier.fillMaxWidth().clickable { onJump(h.start) }
                    ) {
                        Row(Modifier.padding(12.dp)) {
                            Box(Modifier.width(4.dp).height(40.dp).clip(RoundedCornerShape(2.dp)).background(c))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(q, color = Plum, maxLines = 3, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                if (h.note.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("✎ ${h.note}", color = Rose, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = { vm.removeHighlight(h.id) }) {
                                Icon(Icons.Filled.Close, "حذف", tint = PlumSoft)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ───────────────────────── دیالوگ یادداشت ─────────────────────────

@Composable
fun NoteDialog(
    title: String,
    initial: String,
    quote: String,
    colorIdx: Int? = null,
    onColor: (Int) -> Unit = {},
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var text by remember { mutableStateOf(initial) }
    var color by remember { mutableIntStateOf(colorIdx ?: 0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = Color.White,
        title = { Text(title) },
        text = {
            Column {
                Text(quote.take(160), color = PlumSoft, style = MaterialTheme.typography.bodySmall, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    placeholder = { Text("یادداشتت را بنویس…") },
                    modifier = Modifier.fillMaxWidth(), minLines = 3, shape = RoundedCornerShape(16.dp)
                )
                if (colorIdx != null) {
                    Spacer(Modifier.height(10.dp))
                    ColorDots(color) { color = it; onColor(it) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text.trim()) }) { Text("ذخیره", color = Rose) } },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("حذف", color = Color(0xFFE11D48)) }
                TextButton(onClick = onDismiss) { Text("انصراف") }
            }
        }
    )
}
