package com.golbarg.reader.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Rose = Color(0xFFEC4899)
val RoseSoft = Color(0xFFF9A8D4)
val Blush = Color(0xFFFFF1F6)
val BlushDeep = Color(0xFFFFDCE9)
val Plum = Color(0xFF4A2B3A)
val PlumSoft = Color(0xFF8B6B7B)

private val scheme = lightColorScheme(
    primary = Rose,
    onPrimary = Color.White,
    primaryContainer = BlushDeep,
    onPrimaryContainer = Plum,
    secondary = Color(0xFFA78BFA),
    background = Blush,
    surface = Color(0xFFFFFAFC),
    onSurface = Plum,
    onBackground = Plum,
    surfaceVariant = Color(0xFFFFE4EF),
    onSurfaceVariant = PlumSoft,
    outline = Color(0xFFE9B7CD)
)

private fun t(size: Int, w: androidx.compose.ui.text.font.FontWeight = androidx.compose.ui.text.font.FontWeight.Normal) =
    TextStyle(fontFamily = UiFont, fontSize = size.sp, fontWeight = w)

private val typo = Typography(
    headlineMedium = t(26, androidx.compose.ui.text.font.FontWeight.Bold),
    titleLarge = t(20, androidx.compose.ui.text.font.FontWeight.Bold),
    titleMedium = t(16, androidx.compose.ui.text.font.FontWeight.Bold),
    bodyLarge = t(15),
    bodyMedium = t(14),
    bodySmall = t(12),
    labelLarge = t(14, androidx.compose.ui.text.font.FontWeight.Bold),
    labelMedium = t(12),
    labelSmall = t(11)
)

@Composable
fun GolbargTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typo, content = content)
}

/** پس‌زمینه‌ی کاغذ با طرح‌های ملایم. pattern: 0 ساده، 1 نقطه، 2 شطرنجی، 3 قلب، 4 گل */
@Composable
fun PaperBackground(paper: PaperDef, pattern: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(paper.bg)
            if (pattern == 0) return@Canvas
            val ink = if (paper.dark) Color.White.copy(alpha = 0.07f) else paper.ink.copy(alpha = 0.07f)
            val step = 28.dp.toPx()
            when (pattern) {
                1 -> {
                    var y = step / 2
                    while (y < size.height) {
                        var x = step / 2
                        while (x < size.width) {
                            drawCircle(ink, 1.6.dp.toPx(), Offset(x, y)); x += step
                        }
                        y += step
                    }
                }
                2 -> {
                    var x = 0f
                    while (x < size.width) {
                        drawLine(ink, Offset(x, 0f), Offset(x, size.height), 1f); x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(ink, Offset(0f, y), Offset(size.width, y), 1f); y += step
                    }
                }
                3 -> shapes(this, ink, step * 1.6f) { c, r -> heart(c, r) }
                4 -> shapes(this, ink, step * 1.7f) { c, r -> flower(c, r) }
            }
        }
        content()
    }
}

private fun shapes(
    scope: androidx.compose.ui.graphics.drawscope.DrawScope,
    color: Color,
    step: Float,
    build: (Offset, Float) -> Path
) {
    var row = 0
    var y = step / 2
    while (y < scope.size.height + step) {
        var x = if (row % 2 == 0) step / 2 else step
        while (x < scope.size.width + step) {
            scope.drawPath(build(Offset(x, y), step * 0.16f), color)
            x += step
        }
        y += step * 0.9f
        row++
    }
}

private fun heart(c: Offset, r: Float): Path = Path().apply {
    moveTo(c.x, c.y + r)
    cubicTo(c.x - r * 2.2f, c.y - r * 0.4f, c.x - r * 0.8f, c.y - r * 1.8f, c.x, c.y - r * 0.6f)
    cubicTo(c.x + r * 0.8f, c.y - r * 1.8f, c.x + r * 2.2f, c.y - r * 0.4f, c.x, c.y + r)
    close()
}

private fun flower(c: Offset, r: Float): Path = Path().apply {
    for (i in 0 until 5) {
        val a = Math.toRadians(i * 72.0 - 90.0)
        val px = c.x + (Math.cos(a) * r * 1.1f).toFloat()
        val py = c.y + (Math.sin(a) * r * 1.1f).toFloat()
        addOval(androidx.compose.ui.geometry.Rect(px - r * 0.75f, py - r * 0.75f, px + r * 0.75f, py + r * 0.75f))
    }
    addOval(androidx.compose.ui.geometry.Rect(c.x - r * 0.45f, c.y - r * 0.45f, c.x + r * 0.45f, c.y + r * 0.45f))
}
