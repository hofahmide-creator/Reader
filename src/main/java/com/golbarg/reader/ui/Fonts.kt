package com.golbarg.reader.ui

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.golbarg.reader.R

/** weights: 0 سبک، 1 معمولی، 2 ضخیم */
class FontDef(val label: String, val files: Map<Int, Int>)

val PersianFonts = listOf(
    FontDef("وزیرمتن", mapOf(0 to R.font.vazirmatn_light, 1 to R.font.vazirmatn_regular, 2 to R.font.vazirmatn_bold)),
    FontDef("نسخ", mapOf(1 to R.font.naskh_regular, 2 to R.font.naskh_bold)),
    FontDef("امیری", mapOf(1 to R.font.amiri_regular, 2 to R.font.amiri_bold))
)

val EnglishFonts = listOf(
    FontDef("Nunito", mapOf(0 to R.font.nunito_light, 1 to R.font.nunito_regular, 2 to R.font.nunito_bold)),
    FontDef("Lora", mapOf(1 to R.font.lora_regular, 2 to R.font.lora_bold)),
    FontDef("Merriweather", mapOf(0 to R.font.merri_light, 1 to R.font.merri_regular, 2 to R.font.merri_bold)),
    FontDef("Playfair", mapOf(1 to R.font.playfair_regular, 2 to R.font.playfair_bold)),
    FontDef("Vazirmatn", mapOf(0 to R.font.vazirmatn_light, 1 to R.font.vazirmatn_regular, 2 to R.font.vazirmatn_bold))
)

private val cache = HashMap<Int, Typeface>()

fun loadTypeface(context: Context, def: FontDef, weight: Int): Typeface {
    val order = listOf(weight, 1, 2, 0)
    val resId = order.firstNotNullOfOrNull { def.files[it] } ?: R.font.vazirmatn_regular
    return cache.getOrPut(resId) {
        context.resources.getFont(resId)
    }
}

/** فونت وزیرمتن برای خود رابط برنامه */
val UiFont = FontFamily(
    Font(R.font.vazirmatn_light, FontWeight.Light),
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

class PaperDef(
    val label: String,
    val bg: Color,
    val ink: Color,
    val dark: Boolean
)

val Papers = listOf(
    PaperDef("سفید", Color(0xFFFFFFFF), Color(0xFF2B2B33), false),
    PaperDef("کاغذ کرمی", Color(0xFFF6EBD3), Color(0xFF3B2F25), false),
    PaperDef("گل‌بهی", Color(0xFFFFE9F1), Color(0xFF4A2B3A), false),
    PaperDef("یاسی", Color(0xFFEFE7FB), Color(0xFF34284F), false),
    PaperDef("نعنایی", Color(0xFFE3F5EA), Color(0xFF223D30), false),
    PaperDef("هلویی", Color(0xFFFFE8D9), Color(0xFF4D3022), false),
    PaperDef("آبی شیری", Color(0xFFE5F1FB), Color(0xFF1F3550), false),
    PaperDef("شب بنفش", Color(0xFF241B35), Color(0xFFE9E1F7), true),
    PaperDef("شب", Color(0xFF14141A), Color(0xFFCFCFD8), true)
)

val PatternNames = listOf("ساده", "نقطه‌ای", "شطرنجی", "قلبی", "گلی")
