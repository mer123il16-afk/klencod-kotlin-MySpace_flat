package com.myspace.games

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val DEVELOPER = "مهند العايدي"
private const val TITLE = "Z ZONE"
private const val LENGTH = 6f
/** أول مرة بس: مشهد المطور بعد ما يخلص الإعلان. */
private const val CREDIT = 3.5f
private val GREEN = Color(0xFF39FF6A)
private val YELLOW = Color(0xFFFFF23A)

/**
 * مقدمة 6 ثواني بكل دخول، ما تتخطى: الرمز يطير ويتوهج، حلقات، بعدين الاسم حرف حرف.
 * أول مرة بس يطلع بعدها اسم المطور بنفس الستايل ويختفي.
 */
@Composable
fun Splash(firstTime: Boolean, done: () -> Unit) {
    // العداد نحسبه من الإطارات: ما ينط إذا الحركة مطفية بالموبايل أو طلعت ورجعت
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val end = if (firstTime) LENGTH + CREDIT else LENGTH
        var last = withFrameMillis { it }
        while (t < end) {
            val now = withFrameMillis { it }
            t += (now - last).coerceAtMost(50L) / 1000f
            last = now
        }
        done()
    }

    /** جزء من الزمن بين ثانيتين، من 0 إلى 1. */
    fun stage(from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            if (t < 2.9f) Symbol(
                fly = FastOutSlowInEasing.transform(stage(0.1f, 0.9f)),
                rings = stage(0.8f, 1.8f),
                leave = stage(2.4f, 2.9f)
            )
            else if (t < LENGTH) {
                val fade = 1f - stage(5.4f, LENGTH)
                Column(
                    Modifier.graphicsLayer { alpha = fade },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pulse(stage(2.9f, 3.6f))
                        Spacer(Modifier.width(10.dp))
                        TITLE.forEachIndexed { i, letter ->
                            val start = 3.4f + i * 0.18f
                            val shown = stage(start, start + 0.15f)
                            val color = lerp(GREEN, Color.White, stage(start + 0.1f, start + 0.45f))
                            Text(
                                letter.toString(),
                                style = TextStyle(
                                    color = color,
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    shadow = Shadow(color.copy(alpha = 0.9f), Offset.Zero, 30f)
                                ),
                                modifier = Modifier.graphicsLayer {
                                    alpha = shown
                                    translationY = (1f - shown) * 30f
                                }
                            )
                        }
                    }
                }
            }
            else Developer(t - LENGTH)
        }
    }
}

/** "مطور مهند العايدي": خط نبض، الكلمات تطلع وحدة وحدة بالأخضر وتبيض، وبعدين تختفي. */
@Composable
private fun Developer(t: Float) {
    fun stage(from: Float, to: Float) = ((t - from) / (to - from)).coerceIn(0f, 1f)
    Column(
        Modifier.graphicsLayer { alpha = 1f - stage(CREDIT - 0.6f, CREDIT) },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Pulse(stage(0f, 0.7f))
        Spacer(Modifier.height(12.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            // الحروف العربية ما تنفصل، فتطلع كلمة كلمة
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                "مطور $DEVELOPER".split(" ").forEachIndexed { i, word ->
                    val start = 0.5f + i * 0.35f
                    val shown = stage(start, start + 0.3f)
                    val color = lerp(GREEN, Color.White, stage(start + 0.2f, start + 0.7f))
                    Text(
                        word,
                        style = TextStyle(
                            color = color,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            shadow = Shadow(color.copy(alpha = 0.9f), Offset.Zero, 30f)
                        ),
                        modifier = Modifier.graphicsLayer {
                            alpha = shown
                            translationY = (1f - shown) * 30f
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun Symbol(fly: Float, rings: Float, leave: Float) {
    Box(
        Modifier.size(240.dp).graphicsLayer {
            alpha = 1f - leave
            scaleX = 1f - leave * 0.3f
            scaleY = 1f - leave * 0.3f
        },
        contentAlignment = Alignment.Center
    ) {
        // ذيل ملون ورا الرمز وهو طاير
        if (fly < 1f) {
            ZGlyph(fly - 0.16f, GREEN, 0.3f)
            ZGlyph(fly - 0.08f, YELLOW, 0.5f)
        }
        Canvas(Modifier.fillMaxSize()) {
            // حلقات تنرسم من الأسفل يسار
            for (i in 0 until 2) {
                val inset = 6.dp.toPx() + i * 17.dp.toPx()
                val area = Size(size.width - inset * 2, size.height - inset * 2)
                val corner = Offset(inset, inset)
                val sweep = (rings * 1.3f - i * 0.3f).coerceIn(0f, 1f) * (170f - i * 25f)
                drawArc(Color.White.copy(alpha = 0.18f), 60f, sweep, false, corner, area, style = Stroke(18.dp.toPx(), cap = StrokeCap.Round))
                drawArc(Color.White, 60f, sweep, false, corner, area, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        ZGlyph(fly, lerp(GREEN, Color.White, ((fly - 0.6f) / 0.4f).coerceIn(0f, 1f)), 1f)
    }
}

/** حرف Z من صورتك، بموقعه على مسار الطيران من فوق يمين إلى الوسط. */
@Composable
private fun ZGlyph(fly: Float, color: Color, strength: Float) {
    val p = fly.coerceIn(0f, 1f)
    val move = Modifier.size(150.dp).graphicsLayer {
        translationX = (1f - p) * 420.dp.toPx()
        translationY = -(1f - p) * 220.dp.toPx()
        rotationZ = (1f - p) * 55f
        alpha = if (fly <= 0f) 0f else strength
    }
    Box(move) {
        Image(painterResource(R.drawable.z_glow), null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(color))
        Image(painterResource(R.drawable.z_glyph), null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(color))
    }
}

/** خط نبض ينرسم قبل الاسم. */
@Composable
private fun Pulse(progress: Float) {
    Canvas(Modifier.size(90.dp, 50.dp)) {
        val w = size.width
        val h = size.height
        val full = Path().apply {
            moveTo(0f, h * 0.6f)
            lineTo(w * 0.28f, h * 0.6f)
            lineTo(w * 0.42f, h * 0.15f)
            lineTo(w * 0.56f, h * 0.9f)
            lineTo(w * 0.72f, h * 0.15f)
            lineTo(w * 0.86f, h * 0.75f)
            lineTo(w, h * 0.6f)
        }
        val part = Path()
        val measure = PathMeasure()
        measure.setPath(full, false)
        measure.getSegment(0f, measure.length * progress, part, true)
        val color = lerp(GREEN, Color.White, ((progress - 0.7f) / 0.3f).coerceIn(0f, 1f))
        drawPath(part, color.copy(alpha = 0.25f), style = Stroke(12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(part, color, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
