package com.myspace.games

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource

val GLOW_NAMES = listOf("متوقفة", "هادئة", "قوية")
val FILTER_NAMES = listOf("عادي", "سينمائي", "متوهج")

/** خلفية وإضاءة داخل التطبيق فقط. ما تلمس اللعبة ولا النظام. */
@Composable
fun Backdrop(accent: Color, glow: Int) {
    val pulse = if (glow == 2) {
        val loop = rememberInfiniteTransition(label = "glow")
        val value by loop.animateFloat(
            0.7f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "pulse"
        )
        value
    } else 1f

    Box(Modifier.fillMaxSize()) {
        Image(
            painterResource(R.drawable.z_logo), contentDescription = null,
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().aspectRatio(1f).alpha(0.14f)
        )
        if (glow > 0) Canvas(Modifier.fillMaxSize()) {
            val strength = (if (glow == 2) 0.45f else 0.22f) * pulse
            val radius = size.maxDimension * 0.55f
            listOf(Offset(0f, 0f), Offset(size.width, size.height)).forEach { corner ->
                drawCircle(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = strength), Color.Transparent), corner, radius
                    ),
                    radius, corner
                )
            }
        }
    }
}

/** طبقة شكلية فوق واجهة التطبيق. */
fun Modifier.appFilter(filter: Int, accent: Color) = drawWithContent {
    drawContent()
    if (filter == 1) {
        drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)), center, size.maxDimension * 0.65f))
        drawRect(Color(0xFFFF8A3D).copy(alpha = 0.05f))
    } else if (filter == 2) {
        drawRect(Brush.verticalGradient(listOf(accent.copy(alpha = 0.18f), Color.Transparent, accent.copy(alpha = 0.18f))))
    }
}
