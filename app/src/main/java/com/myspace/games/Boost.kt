package com.myspace.games

import android.content.Context

/** أوامر أندرويد الرسمية للعبة وحدها. ما تلمس ملفاتها. */
object Boost {
    val SCALES = listOf(100, 90, 80, 70)
    val FPS = listOf(0, 30, 45, 60, 90, 120)

    fun overlay(scale: Int, fps: Int): String {
        val parts = mutableListOf("mode=2")
        if (scale < 100) parts.add("downscaleFactor=0.${scale / 10}")
        if (fps > 0) parts.add("fps=$fps")
        return parts.joinToString(",")
    }

    private fun valid(pkg: String) = pkg.matches(Regex("[A-Za-z0-9_.]+"))

    private fun prefs(c: Context) = c.getSharedPreferences("engine", Context.MODE_PRIVATE)

    fun applied(c: Context, pkg: String): String? = prefs(c).getString("now_$pkg", null)

    /** يحفظ الإعداد الأصلي أول مرة، وبعدين يطبق الجديد. */
    fun apply(c: Context, pkg: String, scale: Int, fps: Int, done: (Boolean, String) -> Unit) {
        if (!valid(pkg)) return done(false, "اسم حزمة غير صالح")
        Shell.run("device_config get game_overlay $pkg") { ok, old ->
            if (!ok) return@run done(false, old)
            val p = prefs(c)
            if (!p.contains("old_$pkg")) p.edit().putString("old_$pkg", old).apply()
            val value = overlay(scale, fps)
            Shell.run("device_config put game_overlay $pkg $value && cmd game mode performance $pkg") { done2, out ->
                if (done2) p.edit().putString("now_$pkg", value).apply()
                done(done2, out)
            }
        }
    }

    fun reset(c: Context, pkg: String, done: (Boolean, String) -> Unit) {
        if (!valid(pkg)) return done(false, "اسم حزمة غير صالح")
        val old = prefs(c).getString("old_$pkg", null) ?: return done(true, "")
        val restore = if (old == "null" || old.isBlank()) "device_config delete game_overlay $pkg"
        else "device_config put game_overlay $pkg '${old.replace("'", "")}'"
        Shell.run("$restore && cmd game mode standard $pkg") { ok, out ->
            if (ok) prefs(c).edit().remove("old_$pkg").remove("now_$pkg").apply()
            done(ok, out)
        }
    }

    /** يترجم كود اللعبة مسبقاً. يفيد التحميل أكثر من الفريمات. */
    fun compile(pkg: String, done: (Boolean, String) -> Unit) {
        if (!valid(pkg)) return done(false, "اسم حزمة غير صالح")
        Shell.run("cmd package compile -m speed -f $pkg", done)
    }
}
