package com.golbarg.reader.data

import android.content.Context

data class ReaderSettings(
    val faFont: Int = 0,
    val enFont: Int = 0,
    val sizeSp: Float = 18f,
    val weight: Int = 1,          // 0 سبک، 1 معمولی، 2 ضخیم
    val lineSpacing: Float = 1.6f,
    val marginDp: Int = 22,
    val justify: Boolean = true,
    val paper: Int = 1,
    val pattern: Int = 0,
    val hlColor: Int = 0
)

class SettingsStore(context: Context) {
    private val sp = context.getSharedPreferences("reader_settings", Context.MODE_PRIVATE)

    fun load(): ReaderSettings {
        val d = ReaderSettings()
        return ReaderSettings(
            faFont = sp.getInt("faFont", d.faFont),
            enFont = sp.getInt("enFont", d.enFont),
            sizeSp = sp.getFloat("sizeSp", d.sizeSp),
            weight = sp.getInt("weight", d.weight),
            lineSpacing = sp.getFloat("lineSpacing", d.lineSpacing),
            marginDp = sp.getInt("marginDp", d.marginDp),
            justify = sp.getBoolean("justify", d.justify),
            paper = sp.getInt("paper", d.paper),
            pattern = sp.getInt("pattern", d.pattern),
            hlColor = sp.getInt("hlColor", d.hlColor)
        )
    }

    fun save(s: ReaderSettings) {
        sp.edit()
            .putInt("faFont", s.faFont).putInt("enFont", s.enFont)
            .putFloat("sizeSp", s.sizeSp).putInt("weight", s.weight)
            .putFloat("lineSpacing", s.lineSpacing).putInt("marginDp", s.marginDp)
            .putBoolean("justify", s.justify).putInt("paper", s.paper)
            .putInt("pattern", s.pattern).putInt("hlColor", s.hlColor)
            .apply()
    }
}
