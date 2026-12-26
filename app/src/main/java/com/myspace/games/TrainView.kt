package com.myspace.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

val TRAIN_NAMES = listOf("تدريب التصويب", "رد الفعل", "تتبع الهدف", "اختبار اللمس")

/** ألعاب تدريب داخل التطبيق: 0 تصويب، 1 رد فعل، 2 تتبع، 3 لمس. */
class TrainView(context: Context, private val mode: Int) : View(context) {
    private val store = context.getSharedPreferences("train", Context.MODE_PRIVATE)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var running = false
    private var message = "المس للبدء"
    private var startedAt = 0L

    private var tx = 0f
    private var ty = 0f
    private var hits = 0
    private var misses = 0

    private var green = false
    private var greenAt = 0L
    private var round = 0
    private var total = 0L

    private var finger: Pair<Float, Float>? = null
    private var onTarget = 0L
    private var lastFrame = 0L
    private var fingers = 0
    private var points = listOf<Pair<Float, Float>>()

    private val radius get() = context.dp(28).toFloat()
    private val length = if (mode == 0) 30_000L else 20_000L

    private val turnGreen = Runnable {
        green = true
        greenAt = SystemClock.uptimeMillis()
        message = "الآن!"
        invalidate()
    }

    private fun now() = SystemClock.uptimeMillis()

    private fun begin() {
        running = true
        startedAt = now()
        lastFrame = startedAt
        hits = 0
        misses = 0
        onTarget = 0
        round = 0
        total = 0
        message = ""
        if (mode == 0) move()
        if (mode == 1) await()
        invalidate()
    }

    private fun move() {
        tx = radius + Random.nextFloat() * (width - 2 * radius)
        ty = radius * 2 + Random.nextFloat() * (height - 3 * radius)
    }

    private fun await() {
        green = false
        message = "انتظر اللون الأخضر..."
        postDelayed(turnGreen, Random.nextLong(1500, 4000))
    }

    private fun finish(text: String, key: String, value: Int, lowerIsBetter: Boolean) {
        running = false
        val best = store.getInt(key, 0)
        val better = best == 0 || if (lowerIsBetter) value < best else value > best
        if (better && value > 0) store.edit().putInt(key, value).apply()
        message = text + if (better && value > 0) " • رقم قياسي!" else " • رقمك $best"
        finger = null
        startedAt = now()
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        if (mode == 3) {
            val lifting = action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL
            points = if (lifting) emptyList() else (0 until event.pointerCount)
                .filter { action != MotionEvent.ACTION_POINTER_UP || it != event.actionIndex }
                .map { event.getX(it) to event.getY(it) }
            fingers = maxOf(fingers, points.size)
            message = "الآن ${points.size} • أقصى $fingers أصابع"
            invalidate()
            return true
        }
        if (!running) {
            // نص ثانية حتى ما تبدي جولة جديدة بالغلط
            if (action == MotionEvent.ACTION_DOWN && now() - startedAt > 500) begin()
            return true
        }
        when (mode) {
            0 -> if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                val i = event.actionIndex
                if (hypot(event.getX(i) - tx, event.getY(i) - ty) <= radius * 1.2f) {
                    hits++
                    move()
                } else misses++
                invalidate()
            }
            1 -> if (action == MotionEvent.ACTION_DOWN) {
                if (!green) {
                    removeCallbacks(turnGreen)
                    misses++
                    await()
                    message = "استعجلت! انتظر الأخضر"
                } else {
                    total += now() - greenAt
                    round++
                    if (round == 5) finish("معدلك ${total / 5}ms", "reaction", (total / 5).toInt(), true)
                    else await()
                }
                invalidate()
            }
            2 -> finger = if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) null
            else event.x to event.y
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawColor(if (mode == 1 && running) (if (green) 0xFF12803C.toInt() else 0xFF7A1218.toInt()) else 0xFF101116.toInt())
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = context.dp(20).toFloat()
        val left = ((length - (now() - startedAt)) / 1000 + 1).coerceAtLeast(0)
        if (running && mode == 0) {
            paint.color = accentColor
            canvas.drawCircle(tx, ty, radius, paint)
            paint.color = Color.WHITE
            canvas.drawCircle(tx, ty, radius / 3, paint)
            canvas.drawText("$left ث • إصابات $hits", width / 2f, context.dp(28).toFloat(), paint)
            if (now() - startedAt >= length) {
                finish("$hits إصابة • دقة ${Rank.accuracy(hits, misses)}%", "aim", hits, false)
            }
            postInvalidateDelayed(100)
        }
        if (running && mode == 2) {
            val time = now()
            val t = (time - startedAt) / 1000f
            tx = width / 2f + cos(t * 1.3f) * width * 0.35f
            ty = height / 2f + sin(t * 2.1f) * height * 0.3f
            val inside = finger?.let { hypot(it.first - tx, it.second - ty) <= radius * 1.6f } == true
            if (inside) onTarget += time - lastFrame
            lastFrame = time
            paint.color = if (inside) 0xFF39FF6A.toInt() else accentColor
            canvas.drawCircle(tx, ty, radius * 1.3f, paint)
            paint.color = Color.WHITE
            canvas.drawText("$left ث • تتبع ${onTarget * 100 / (time - startedAt).coerceAtLeast(1)}%", width / 2f, context.dp(28).toFloat(), paint)
            if (time - startedAt >= length) {
                val score = (onTarget * 100 / length).toInt().coerceAtMost(100)
                finish("تتبعت $score%", "track", score, false)
            }
            postInvalidateOnAnimation()
        }
        if (mode == 3) {
            paint.color = accentColor
            points.forEach { canvas.drawCircle(it.first, it.second, radius * 1.4f, paint) }
        }
        paint.color = Color.WHITE
        val text = if (mode == 3 && fingers == 0) "حط أصابعك على الشاشة" else message
        canvas.drawText(text, width / 2f, height / 2f, paint)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(turnGreen)
        running = false
        super.onDetachedFromWindow()
    }
}
