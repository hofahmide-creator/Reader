package com.golbarg.reader.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.golbarg.reader.data.BookMeta
import com.golbarg.reader.util.fmt

private val covers = listOf(
    listOf(Color(0xFFF472B6), Color(0xFFFBCFE8)),
    listOf(Color(0xFFA78BFA), Color(0xFFDDD6FE)),
    listOf(Color(0xFF34D399), Color(0xFFA7F3D0)),
    listOf(Color(0xFFFB923C), Color(0xFFFED7AA)),
    listOf(Color(0xFF38BDF8), Color(0xFFBAE6FD))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(vm: AppViewModel) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importBook(uri)
    }
    val mimes = arrayOf(
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "text/plain",
        "application/msword"
    )
    var toDelete by remember { mutableStateOf<BookMeta?>(null) }
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(vm.message) {
        vm.message?.let { snack.showSnackbar(it); vm.message = null }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = Blush,
            snackbarHost = { SnackbarHost(snack) },
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { if (!vm.importing) launcher.launch(mimes) },
                    containerColor = Rose,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(24.dp)
                ) {
                    if (vm.importing) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Add, null)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (vm.importing) "در حال خواندن فایل…" else "افزودن کتاب")
                }
            }
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize()) {
                Header(vm.books.size)
                if (vm.books.isEmpty()) {
                    Empty()
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(vm.books, key = { it.id }) { b ->
                            BookCard(b, onOpen = { vm.open(b) }, onDelete = { toDelete = b })
                        }
                    }
                }
            }
        }

        if (vm.opening) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.6f)), Alignment.Center) {
                CircularProgressIndicator(color = Rose)
            }
        }

        toDelete?.let { b ->
            AlertDialog(
                onDismissRequest = { toDelete = null },
                title = { Text("حذف کتاب") },
                text = { Text("«${b.title}» همراه با هایلایت‌ها و یادداشت‌هایش حذف شود؟") },
                confirmButton = {
                    TextButton(onClick = { vm.delete(b); toDelete = null }) { Text("حذف", color = Color(0xFFE11D48)) }
                },
                dismissButton = { TextButton(onClick = { toDelete = null }) { Text("انصراف") } },
                shape = RoundedCornerShape(24.dp),
                containerColor = Color.White
            )
        }
    }
}

@Composable
private fun Header(count: Int) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(BlushDeep, Blush)))
            .statusBarsPadding()
            .padding(24.dp, 20.dp, 24.dp, 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Favorite, null, tint = Rose, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text("گلبرگ", style = MaterialTheme.typography.headlineMedium, color = Plum)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (count == 0) "کتابخانه‌ی کوچک تو" else "${count.fmt(true)} کتاب در کتابخانه‌ی تو",
            style = MaterialTheme.typography.bodyMedium,
            color = PlumSoft
        )
    }
}

@Composable
private fun Empty() {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.size(96.dp).clip(CircleShape).background(BlushDeep),
            contentAlignment = Alignment.Center
        ) { Text("📖", style = MaterialTheme.typography.headlineMedium) }
        Spacer(Modifier.height(16.dp))
        Text("هنوز کتابی نداری", style = MaterialTheme.typography.titleMedium, color = Plum)
        Spacer(Modifier.height(6.dp))
        Text(
            "با دکمه‌ی پایین یک فایل PDF یا Word اضافه کن\nتا شروع به خواندن کنیم.",
            style = MaterialTheme.typography.bodyMedium,
            color = PlumSoft,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BookCard(b: BookMeta, onOpen: () -> Unit, onDelete: () -> Unit) {
    val pal = covers[(b.id.hashCode().and(0x7fffffff)) % covers.size]
    val pct = if (b.charCount > 0) (b.lastOffset * 100f / b.charCount).toInt().coerceIn(0, 100) else 0
    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BlushDeep),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(62.dp, 84.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(pal)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    b.ext.uppercase().ifEmpty { "BOOK" },
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(b.title, style = MaterialTheme.typography.titleMedium, color = Plum, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${b.highlights.size.fmt(true)} هایلایت · ${b.chapters.size.fmt(true)} فصل",
                    style = MaterialTheme.typography.bodySmall, color = PlumSoft
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { pct / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = Rose,
                    trackColor = BlushDeep
                )
                Spacer(Modifier.height(4.dp))
                Text("${pct.fmt(true)}٪ خوانده شده", style = MaterialTheme.typography.labelSmall, color = PlumSoft)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, "حذف", tint = PlumSoft)
            }
        }
    }
}
