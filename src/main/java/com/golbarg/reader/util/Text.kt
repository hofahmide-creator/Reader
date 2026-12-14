package com.golbarg.reader.util

/** تبدیل ارقام انگلیسی به فارسی. */
fun String.toFaDigits(): String {
    val sb = StringBuilder(length)
    for (c in this) sb.append(if (c in '0'..'9') ('۰' + (c - '0')) else c)
    return sb.toString()
}

fun Int.fmt(fa: Boolean): String = if (fa) toString().toFaDigits() else toString()

fun isArabicScript(c: Char): Boolean {
    val x = c.code
    return (x in 0x0600..0x06FF) || (x in 0x0750..0x077F) || (x in 0xFB50..0xFDFF) || (x in 0xFE70..0xFEFF)
}

fun isLatinLetter(c: Char): Boolean = c.isLetter() && !isArabicScript(c)

/** آیا متن غالباً فارسی/عربی است؟ */
fun looksRtl(s: CharSequence, limit: Int = 20000): Boolean {
    var fa = 0
    var en = 0
    val n = minOf(s.length, limit)
    for (i in 0 until n) {
        val c = s[i]
        if (isArabicScript(c)) fa++ else if (c.isLetter()) en++
    }
    return fa >= en
}

/** یکسان‌سازی حروف عربی و اشکال نمایشی که از PDF می‌آیند. */
fun normalizePersian(s: String): String {
    val n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKC)
    val sb = StringBuilder(n.length)
    for (c in n) {
        when (c) {
            'ي', 'ى' -> sb.append('ی')
            'ك' -> sb.append('ک')
            'ـ' -> {} // کشیده
            '​', '﻿', '­' -> {}
            else -> sb.append(c)
        }
    }
    return sb.toString()
}
