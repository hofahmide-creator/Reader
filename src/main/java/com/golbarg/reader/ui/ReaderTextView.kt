package com.golbarg.reader.ui

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.Layout
import android.view.ActionMode
import android.view.GestureDetector
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.widget.TextView

/** هایلایت نسبت به متن همین صفحه (نه کل کتاب) */
class HlSpan(val id: String, val start: Int, val end: Int, val color: Int, val hasNote: Boolean)

const val ACTION_HIGHLIGHT = 1
const val ACTION_NOTE = 2

/**
 * TextView انتخاب‌پذیر که هایلایت را به‌صورت «خط افقی صاف» زیر متن می‌کشد.
 */
@SuppressLint("ViewConstructor")
class ReaderTextView(context: Context) : TextView(context) {

    var pageStart: Int = 0
    var prefixLen: Int = 0
    var boundKey: String = ""
    var highlights: List<HlSpan> = emptyList()
        set(value) { field = value; invalidate() }

    /** (نوع کار، شروع کلی، پایان کلی) */
    var onAction: (Int, Int, Int) -> Unit = { _, _, _ -> }
    var onTapHighlight: (String) -> Unit = {}
    var onTapPlain: (Float) -> Unit = {}
    /** +1: انگشت به چپ کشیده شد، -1: به راست */
    var onSwipe: (Int) -> Unit = {}

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()
    private val rect = RectF()

    private val detector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            if (hasSelection()) return false
            val off = getOffsetForPosition(e.x, e.y)
            val hit = highlights.firstOrNull { off >= it.start && off < it.end }
            if (hit != null) onTapHighlight(hit.id) else onTapPlain(e.x / width.coerceAtLeast(1))
            return false
        }

        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
            if (hasSelection() || e1 == null) return false
            val dx = e2.x - e1.x
            val dy = e2.y - e1.y
            if (kotlin.math.abs(dx) > 120 && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.5f) {
                onSwipe(if (dx < 0) 1 else -1)
                return true
            }
            return false
        }
    })

    init {
        includeFontPadding = false
        setTextIsSelectable(true)
        breakStrategy = Layout.BREAK_STRATEGY_SIMPLE
        hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG_LTR
        highlightColor = 0x66F9A8C9
        setBackgroundColor(0)

        val cb = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                menu.clear()
                menu.add(0, 1, 0, "هایلایت")
                menu.add(0, 2, 1, "یادداشت")
                menu.add(0, 3, 2, "کپی")
                return true
            }
            override fun onPrepareActionMode(mode: ActionMode, menu: Menu) = false
            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                val s = selectionStart.coerceAtLeast(0)
                val e = selectionEnd.coerceAtLeast(0)
                val a = minOf(s, e)
                val b = maxOf(s, e)
                if (b <= a) { mode.finish(); return true }
                when (item.itemId) {
                    1 -> onAction(ACTION_HIGHLIGHT, toGlobal(a), toGlobal(b))
                    2 -> onAction(ACTION_NOTE, toGlobal(a), toGlobal(b))
                    3 -> {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("text", text.subSequence(a, b)))
                    }
                }
                mode.finish()
                return true
            }
            override fun onDestroyActionMode(mode: ActionMode) {}
        }
        customSelectionActionModeCallback = cb
        customInsertionActionModeCallback = object : ActionMode.Callback {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu) = false
            override fun onPrepareActionMode(mode: ActionMode, menu: Menu) = false
            override fun onActionItemClicked(mode: ActionMode, item: MenuItem) = false
            override fun onDestroyActionMode(mode: ActionMode) {}
        }
    }

    private fun toGlobal(pageOffset: Int): Int = pageStart + (pageOffset - prefixLen).coerceAtLeast(0)

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        detector.onTouchEvent(event)
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        val l = layout
        val t = text
        if (l != null && highlights.isNotEmpty()) {
            val thick = (textSize * 0.11f).coerceAtLeast(3f)
            val gap = textSize * 0.16f
            val padL = totalPaddingLeft.toFloat()
            val padT = totalPaddingTop.toFloat()
            for (h in highlights) {
                val s = h.start.coerceIn(0, t.length)
                val e = h.end.coerceIn(0, t.length)
                if (e <= s) continue
                linePaint.color = h.color
                dotPaint.color = h.color
                val firstLine = l.getLineForOffset(s)
                val lastLine = l.getLineForOffset(maxOf(s, e - 1))
                for (line in firstLine..lastLine) {
                    val ls = maxOf(s, l.getLineStart(line))
                    var le = minOf(e, l.getLineEnd(line))
                    while (le > ls && t[le - 1].isWhitespace()) le--
                    if (le <= ls) continue
                    l.getSelectionPath(ls, le, path)
                    path.computeBounds(rect, true)
                    val y = l.getLineBaseline(line) + padT + gap
                    val left = rect.left + padL
                    val right = rect.right + padL
                    canvas.drawRoundRect(left, y, right, y + thick, thick / 2, thick / 2, linePaint)
                    if (h.hasNote && line == lastLine) {
                        val rtl = l.getParagraphDirection(line) == Layout.DIR_RIGHT_TO_LEFT
                        canvas.drawCircle(if (rtl) left else right, y + thick / 2, thick * 1.5f, dotPaint)
                    }
                }
            }
        }
        super.onDraw(canvas)
    }
}
