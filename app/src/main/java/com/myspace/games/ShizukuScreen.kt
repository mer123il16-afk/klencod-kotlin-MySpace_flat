package com.myspace.games

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

private const val SHIZUKU = "moe.shizuku.privileged.api"

/** تفعيل Shizuku خطوة خطوة، مع اختبار حقيقي إن الأوامر تشتغل. */
fun Context.shizukuView(): View {
    val root = LinearLayout(this)
    root.orientation = LinearLayout.VERTICAL
    root.layoutDirection = View.LAYOUT_DIRECTION_RTL
    root.setPadding(dp(12), dp(8), dp(12), dp(24))
    root.addView(label("تفعيل Shizuku", 20f, accentColor))

    val status = label("", 15f)
    status.background = rounded(TILE, 14, 0x33FFFFFF)
    status.setPadding(dp(14), dp(14), dp(14), dp(14))
    root.addView(status)

    fun installed() = packageManager.getLaunchIntentForPackage(SHIZUKU) != null
    fun open(intent: Intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Toast.makeText(this, "ما كدرت أفتحه، دوّر Shizuku بمتجر Play", Toast.LENGTH_LONG).show()
        }
    }

    var wanted = false
    var test = ""
    var testing = false

    fun refresh() {
        val has = installed()
        val running = Shell.running()
        val ready = Shell.ready()
        status.text = listOf(
            "${if (has) "✓" else "✗"} تطبيق Shizuku منصب",
            "${if (running) "✓" else "✗"} خدمته شغالة",
            "${if (ready) "✓" else "✗"} Z ZONE مسموح له",
            test
        ).filter { it.isNotEmpty() }.joinToString("\n")
        status.setTextColor(if (ready) 0xFF55CC77.toInt() else Color.WHITE)
        // من ترجع من Shizuku نطلب السماح تلقائياً
        if (wanted && running && !ready) {
            wanted = false
            Shell.requestPermission()
        }
        if (ready && test.isEmpty() && !testing) {
            testing = true
            Shell.run("id") { ok, out ->
                testing = false
                test = if (ok && (out.contains("uid=2000") || out.contains("uid=0"))) "✓ اختبار الأوامر نجح: كلشي جاهز"
                else "✗ اختبار الأوامر فشل: $out"
            }
        }
    }

    val action = tile("وصول / تفعيل", active = true, icon = "bolt") {
        test = ""
        val app = packageManager.getLaunchIntentForPackage(SHIZUKU)
        if (app == null) open(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SHIZUKU")))
        else if (!Shell.running()) {
            wanted = true
            open(app)
        } else if (!Shell.ready()) {
            Shell.requestPermission()
        }
        refresh()
    }
    root.addView(action)
    root.addView(label(
        "إذا الخدمة مو شغالة:\n" +
            "1. فعّل «خيارات المطور»: الإعدادات ← حول الهاتف ← اضغط رقم الإصدار 7 مرات.\n" +
            "2. من خيارات المطور فعّل «تصحيح الأخطاء اللاسلكي» (أندرويد 11 وأحدث، وتحتاج Wi-Fi).\n" +
            "3. افتح Shizuku ← الاقتران ← دخّل رمز الاقتران، وبعدين اضغط «بدء».\n" +
            "4. ارجع هنا.\n" +
            "بعد كل إعادة تشغيل للموبايل لازم تضغط «بدء» بـ Shizuku من جديد.\n" +
            "إذا ما طلعت نافذة السماح: Shizuku ← التطبيقات المصرح لها ← فعّل Z ZONE.",
        13f, Color.LTGRAY
    ).also { it.gravity = Gravity.RIGHT })

    val tick = object : Runnable {
        override fun run() {
            refresh()
            root.postDelayed(this, 1500)
        }
    }
    root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) {
            tick.run()
        }

        override fun onViewDetachedFromWindow(v: View) {
            root.removeCallbacks(tick)
        }
    })
    return ScrollView(this).also { it.addView(root) }
}
