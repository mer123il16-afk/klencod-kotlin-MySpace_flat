package com.myspace.games

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp

/** قسم محرك الأداء داخل نافذة اللعبة. */
@Composable
fun EngineSection(pkg: String) {
    val context = LocalContext.current
    val scale = remember(pkg) { mutableStateOf(100) }
    val fps = remember(pkg) { mutableStateOf(0) }
    val active = remember(pkg) { mutableStateOf(Boost.applied(context, pkg)) }
    val busy = remember(pkg) { mutableStateOf(false) }
    val shizuku = Shell.ready()
    val modern = Build.VERSION.SDK_INT >= 33
    // ما نعرض فريمات أعلى من اللي تدعمه الشاشة
    val top = remember { Tools.rates(context).lastOrNull() ?: 60 }
    val options = Boost.FPS.filter { it <= top }

    fun say(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    Column {
        Text("محرك الأداء (لهاي اللعبة فقط)")
        if (!shizuku) Text("يحتاج Shizuku", color = Color.Gray, fontSize = 12.sp)
        if (!modern) Text("الدقة والفريمات تحتاج أندرويد 13 أو أحدث", color = Color.Gray, fontSize = 12.sp)
        OutlinedButton(
            enabled = shizuku && modern,
            onClick = { scale.value = Boost.SCALES[(Boost.SCALES.indexOf(scale.value) + 1) % Boost.SCALES.size] }
        ) { Text("دقة اللعبة: ${scale.value}%") }
        OutlinedButton(
            enabled = shizuku && modern,
            onClick = { fps.value = options[(options.indexOf(fps.value) + 1) % options.size] }
        ) { Text(if (fps.value == 0) "حد الفريمات: بدون" else "تثبيت الفريمات: ${fps.value}") }
        OutlinedButton(
            enabled = shizuku && modern,
            onClick = {
                Boost.apply(context, pkg, scale.value, fps.value) { ok, out ->
                    active.value = Boost.applied(context, pkg)
                    say(if (ok) "انقبل الأمر. سد اللعبة وافتحها من جديد" else "الجهاز رفض: $out")
                }
            }
        ) { Text("طبّق على اللعبة") }
        active.value?.let { Text("مطبق: $it", color = Color.Gray, fontSize = 12.sp) }
        OutlinedButton(
            enabled = shizuku && active.value != null,
            onClick = {
                Boost.reset(context, pkg) { ok, out ->
                    active.value = Boost.applied(context, pkg)
                    say(if (ok) "رجعت اللعبة لأصلها" else "ما رجعت: $out")
                }
            }
        ) { Text("رجّع اللعبة لأصلها") }
        OutlinedButton(
            enabled = shizuku && !busy.value,
            onClick = {
                busy.value = true
                Boost.compile(pkg) { ok, out ->
                    busy.value = false
                    say(if (ok) "تجهزت اللعبة" else "ما تجهزت: $out")
                }
            }
        ) { Text(if (busy.value) "دا أجهّز... انتظر" else "جهّز اللعبة (تحميل أسرع)") }
    }
}
