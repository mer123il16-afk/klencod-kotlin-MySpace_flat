package com.myspace.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.TextView

const val RED = 0xFFE0202A.toInt()
const val DARK = 0xF2121217.toInt()
const val TILE = 0xFF24242C.toInt()

val CROSS_COLORS = intArrayOf(Color.RED, Color.GREEN, Color.CYAN, Color.YELLOW, Color.WHITE)
val CROSS_COLOR_NAMES = listOf("أحمر", "أخضر", "سماوي", "أصفر", "أبيض")
val CROSS_SHAPES = listOf("علامة +", "نقطة", "دائرة")

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

fun Context.rounded(color: Int, radius: Int) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = dp(radius).toFloat()
}

fun Context.label(text: String, sp: Float = 13f, color: Int = Color.WHITE) =
    TextView(this).also {
        it.text = text
        it.textSize = sp
        it.setTextColor(color)
        it.setPadding(dp(4), dp(4), dp(4), dp(4))
    }

/** زر. إذا enabled = false يبقى ظاهر بلون باهت. */
fun Context.tile(text: String, active: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) =
    label(text, 12f).also {
        it.gravity = Gravity.CENTER
        it.background = rounded(if (active) RED else TILE, 10)
        it.setPadding(dp(8), dp(10), dp(8), dp(10))
        it.alpha = if (enabled) 1f else 0.4f
        it.setOnClickListener { if (enabled) onClick() }
    }

/** دائرة متحركة لقراءة المعالج أو الذاكرة. */
class Gauge(context: Context, private val name: String) : View(context) {
    var percent: Int? = null
        set(value) {
            field = value
            invalidate()
        }
    private var angle = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(cx, cy) - context.dp(6)
        box.set(cx - r, cy - r, cx + r, cy + r)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = context.dp(3).toFloat()
        paint.color = 0x55E0202A
        canvas.drawArc(box, angle, 100f, false, paint)
        canvas.drawArc(box, angle + 180f, 100f, false, paint)
        box.inset(context.dp(7).toFloat(), context.dp(7).toFloat())
        paint.color = TILE
        canvas.drawArc(box, 0f, 360f, false, paint)
        paint.color = RED
        canvas.drawArc(box, -90f, (percent ?: 0) * 3.6f, false, paint)
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.WHITE
        paint.textSize = r / 2.8f
        canvas.drawText(percent?.let { "$it%" } ?: "--", cx, cy, paint)
        paint.textSize = r / 4.5f
        canvas.drawText(name, cx, cy + r / 3f, paint)
        angle = (angle + 2f) % 360f
        postInvalidateDelayed(32)
    }
}

class Crosshair(context: Context, private val shape: Int, private val color: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val c = width / 2f
        paint.color = color
        paint.strokeWidth = context.dp(2).toFloat()
        paint.style = if (shape == 1) Paint.Style.FILL else Paint.Style.STROKE
        when (shape) {
            0 -> {
                val gap = width * 0.15f
                canvas.drawLine(0f, c, c - gap, c, paint)
                canvas.drawLine(c + gap, c, width.toFloat(), c, paint)
                canvas.drawLine(c, 0f, c, c - gap, paint)
                canvas.drawLine(c, c + gap, c, height.toFloat(), paint)
            }
            1 -> canvas.drawCircle(c, c, width / 6f, paint)
            else -> canvas.drawCircle(c, c, c - paint.strokeWidth, paint)
        }
    }
}
