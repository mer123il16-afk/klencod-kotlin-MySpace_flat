package com.myspace.games

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.format.DateFormat
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.concurrent.thread

private fun Context.say(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

private fun Context.column() = LinearLayout(this).also {
    it.orientation = LinearLayout.VERTICAL
    it.layoutDirection = View.LAYOUT_DIRECTION_RTL
    it.setPadding(dp(12), dp(8), dp(12), dp(24))
}

private fun Context.scroll(content: View) = ScrollView(this).also { it.addView(content) }

private fun LinearLayout.row(vararg views: View) {
    val line = LinearLayout(context)
    views.forEach {
        val p = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        p.setMargins(context.dp(4), context.dp(4), context.dp(4), context.dp(4))
        line.addView(it, p)
    }
    addView(line)
}

private fun LinearLayout.title(text: String) = addView(context.label(text, 18f, accentColor))

private fun LinearLayout.note(text: String) = addView(context.label(text, 12f, Color.LTGRAY))

private fun Context.stat() = label("--", 14f).also {
    it.gravity = Gravity.CENTER
    it.background = rounded(TILE, 14, 0x33FFFFFF)
    it.setPadding(dp(6), dp(14), dp(6), dp(14))
}

private fun ping(): Int? = try {
    val start = System.nanoTime()
    Socket().use { it.connect(InetSocketAddress("1.1.1.1", 443), 1500) }
    ((System.nanoTime() - start) / 1_000_000).toInt()
} catch (e: Exception) {
    null
}

/** الرئيسية: قراءات حية وزر تعزيز وأقسام التطبيق. */
fun Context.homeView(go: (Int) -> Unit): View {
    val root = column()
    val temp = stat()
    val ram = stat()
    val battery = stat()
    val screen = stat()
    root.row(temp, ram, battery, screen)
    val update = object : Runnable {
        override fun run() {
            val b = Tools.battery(this@homeView)
            temp.text = "${b.temp}°\nالحرارة"
            ram.text = "${Tools.memory(this@homeView).percent}%\nالذاكرة"
            battery.text = "${b.level}%\nالبطارية"
            screen.text = "${Math.round(Tools.display(this@homeView).refreshRate)}Hz\nالشاشة"
            root.postDelayed(this, 2000)
        }
    }
    root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) {
            update.run()
        }

        override fun onViewDetachedFromWindow(v: View) {
            root.removeCallbacks(update)
        }
    })

    val result = label("", 13f, Color.LTGRAY)
    root.row(tile("تعزيز بضغطة", active = true, icon = "bolt") {
        val b = Tools.battery(this)
        val disk = Tools.storage()
        val warnings = Ready.check(
            b.level, b.charging, b.temp, Tools.memory(this).percent,
            (disk.total - disk.used) / 1_073_741_824.0
        )
        val check = if (warnings.isEmpty()) "✓ جاهز للعب" else warnings.joinToString("\n") { "⚠ $it" }
        result.text = check
        if (Shell.ready()) Tools.clean(this) { result.text = "$check\n$it" }
        else result.text = "$check\nتنظيف الخلفية يحتاج Shizuku"
    })
    root.addView(result)

    val records = getSharedPreferences("train", Context.MODE_PRIVATE)
    val score = Rank.points(records.getInt("aim", 0), records.getInt("reaction", 0), records.getInt("track", 0))
    root.row(
        tile("ألعابي", icon = "screen") { go(0) },
        tile("ساحة التدريب\n${Rank.title(score)}", icon = "target") { go(2) }
    )
    root.row(
        tile("سجلي", icon = "gauge") { go(3) },
        tile("الأدوات", icon = "gear") { go(4) }
    )
    return scroll(root)
}

/** اختيار تمرين، ثم ساحة اللعب تملي المكان. */
fun Context.trainScreen(): View {
    val frame = FrameLayout(this)
    fun menu() {
        frame.removeAllViews()
        val root = column()
        root.title("ساحة التدريب")
        val records = getSharedPreferences("train", Context.MODE_PRIVATE)
        val aim = records.getInt("aim", 0)
        val reaction = records.getInt("reaction", 0)
        val track = records.getInt("track", 0)
        val score = Rank.points(aim, reaction, track)
        root.note("مستواك: ${Rank.title(score)} ($score نقطة)")
        val best = listOf(
            "رقمك: $aim إصابة",
            if (reaction > 0) "رقمك: ${reaction}ms" else "ما جربته",
            "رقمك: $track%",
            "كم إصبع تقرأ شاشتك"
        )
        TRAIN_NAMES.forEachIndexed { i, name ->
            root.row(tile("$name\n${best[i]}", icon = "target") {
                frame.removeAllViews()
                val game = LinearLayout(this)
                game.orientation = LinearLayout.VERTICAL
                game.addView(tile("رجوع للقائمة") { menu() })
                game.addView(TrainView(this, i), LinearLayout.LayoutParams(-1, 0, 1f))
                frame.addView(game)
            })
        }
        frame.addView(scroll(root))
    }
    menu()
    return frame
}

/** خط بياني بسيط للحرارة. */
private class LineChart(context: Context, private val values: List<Int>) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        val low = values.min() - 1
        val high = values.max() + 1
        val pad = context.dp(18).toFloat()
        fun x(i: Int) = pad + i * (width - 2 * pad) / (values.size - 1)
        fun y(v: Int) = height - pad - (v - low) * (height - 2 * pad) / (high - low)
        paint.color = accentColor
        paint.strokeWidth = context.dp(3).toFloat()
        for (i in 1 until values.size) canvas.drawLine(x(i - 1), y(values[i - 1]), x(i), y(values[i]), paint)
        paint.color = Color.LTGRAY
        paint.textSize = context.dp(11).toFloat()
        canvas.drawText("$high°", 0f, pad, paint)
        canvas.drawText("$low°", 0f, height - 2f, paint)
    }
}

/** رسم آخر جلسة وإحصائيات الأسبوع. */
fun Context.statsView(): View {
    val root = column()
    val records = History.list(GameStore(this).prefs.getString("history", "")!!)
    fun appName(pkg: String) = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }
    root.title("سجلي")
    val last = records.lastOrNull()
    if (last == null) {
        root.note("بعد ماكو جلسات. العب دقيقة على الأقل وارجع هنا.")
        return scroll(root)
    }
    root.note("آخر جلسة: ${appName(last.pkg)} • ${DateFormat.format("MM-dd HH:mm", last.time)}")
    root.note("${last.seconds / 60} دقيقة • صرف ${last.used}% • أعلى حرارة ${last.maxTemp}°")
    if (last.temps.size > 1) root.addView(LineChart(this, last.temps), LinearLayout.LayoutParams(-1, dp(150)))
    root.title("هذا الأسبوع")
    val week = History.weekly(records, System.currentTimeMillis())
    val most = week.firstOrNull()?.second ?: 1
    week.forEach { (pkg, seconds) ->
        root.note("${appName(pkg)} — ${Tools.duration(seconds)}")
        val bar = View(this)
        bar.background = rounded(accentColor, 6)
        root.addView(bar, LinearLayout.LayoutParams(dp((seconds * 260 / most).toInt().coerceAtLeast(8)), dp(10)))
    }
    return scroll(root)
}

private fun LinearLayout.slider(text: String, min: Int, max: Int, value: Int, change: (Int) -> Unit) {
    val name = context.label("$text: $value")
    addView(name)
    val bar = SeekBar(context)
    bar.max = max - min
    bar.progress = value - min
    bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(s: SeekBar?, progress: Int, fromUser: Boolean) {
            name.text = "$text: ${progress + min}"
            if (fromUser) change(progress + min)
        }

        override fun onStartTrackingTouch(s: SeekBar?) {}

        override fun onStopTrackingTouch(s: SeekBar?) {}
    })
    addView(bar)
}

/** أوضاع الأداء، التنبيه، فحص النت، وتصميم التصويب. */
fun Context.toolsView(go: (Int) -> Unit): View {
    val root = column()
    val store = GameStore(this)
    val prefs = store.prefs

    root.title("وضع الأداء لكل ألعابك")
    root.note("يتطبق من تشغل اللعبة من هنا. بعض خياراته تحتاج Shizuku.")
    val names = listOf("توفير", "متوازن", "أقصى")
    fun modes(): List<TextView> = names.mapIndexed { i, name ->
        tile(name, active = prefs.getInt("profile", 0) == i + 1) {
            store.saved().forEach { pkg ->
                val c = store.config(pkg)
                store.save(pkg, when (i) {
                    0 -> c.copy(maxHz = false, clean = false, perf = 1)
                    1 -> c.copy(maxHz = false, clean = true, perf = 0)
                    else -> c.copy(maxHz = true, clean = true, dnd = true, perf = 0)
                })
            }
            prefs.edit().putInt("profile", i + 1).apply()
            say("تطبق وضع $name على ${store.saved().size} لعبة")
            go(4)
        }
    }
    root.row(*modes().toTypedArray())

    root.title("تنبيه صوتي")
    var alerts = prefs.getBoolean("alerts", false)
    lateinit var alert: TextView
    fun alertText() = if (alerts) "مفعّل: حرارة 42° أو بطارية 15%" else "متوقف"
    alert = tile(alertText()) {
        alerts = !alerts
        prefs.edit().putBoolean("alerts", alerts).apply()
        alert.text = alertText()
    }
    root.row(alert)

    root.title("فحص النت قبل الماتش")
    val result = label("10 محاولات على 1.1.1.1، مو سيرفر اللعبة", 12f, Color.LTGRAY)
    var busy = false
    root.row(tile("افحص", icon = "refresh") {
        if (!busy) {
            busy = true
            result.text = "دا أفحص..."
            thread {
                val list = List(10) {
                    Thread.sleep(200)
                    ping()
                }
                result.post {
                    result.text = NetTest.report(list)
                    busy = false
                }
            }
        }
    })
    root.addView(result)

    root.title("تصميم علامة التصويب")
    root.note("تفعلها من الدائرة وأنت تلعب. قد تكون ممنوعة ببعض الألعاب.")
    val holder = FrameLayout(this)
    holder.background = rounded(0xFF2A3326.toInt(), 12)
    fun preview() {
        holder.removeAllViews()
        holder.addView(Crosshair(this, 0, CROSS_COLORS[1]), FrameLayout.LayoutParams(dp(72), dp(72), Gravity.CENTER))
    }
    preview()
    root.addView(holder, LinearLayout.LayoutParams(-1, dp(96)))
    root.slider("السمك", 1, 6, prefs.getInt("cross_thick", 2)) {
        prefs.edit().putInt("cross_thick", it).apply()
        preview()
    }
    root.slider("الفتحة", 0, 35, prefs.getInt("cross_gap", 15)) {
        prefs.edit().putInt("cross_gap", it).apply()
        preview()
    }

    root.title("المزيد")
    root.row(tile("مركز السحبات", icon = "gauge") { go(9) })
    root.row(tile("الجهاز", icon = "info") { go(5) }, tile("قياسات الشاشة", icon = "screen") { go(8) })
    return scroll(root)
}

/** حاسبة السحبات: عداد ومصروف وحد أعلى واحتمال حقيقي. ما تزيد الحظ. */
fun Context.pullsView(): View {
    val root = column()
    val prefs = getSharedPreferences("pulls", Context.MODE_PRIVATE)
    fun get(key: String, start: Int = 0) = prefs.getInt(key, start)
    fun put(key: String, value: Int) = prefs.edit().putInt(key, value).apply()

    root.title("مركز السحبات")
    root.note("الجوائز يقررها سيرفر اللعبة، وماكو تطبيق يگدر يزيد حظك. هنا تعرف احتمالك الحقيقي وتحمي فلوسك.")
    val info = label("", 14f)
    info.background = rounded(TILE, 12, 0x33FFFFFF)
    info.setPadding(dp(12), dp(12), dp(12), dp(12))
    fun show() {
        val rate = get("rate", 10) / 10.0
        val since = get("since")
        val spent = get("spent")
        val budget = get("budget")
        val lines = mutableListOf(
            "سحباتك: ${get("total")} • من آخر جائزة: $since",
            "صرفت: $spent" + if (budget > 0) " من حدك $budget" else "",
            "نسبة الجائزة: $rate%",
            "احتمال تطلع خلال 10 سحبات: ${Math.round(PullMath.chance(rate, 10))}%",
            "خلال 100 سحبة: ${Math.round(PullMath.chance(rate, 100))}%",
            "حتى توصل 90% تحتاج ${PullMath.pullsFor(rate, 90.0)} سحبة تقريباً",
            "السحبة الجاية احتمالها يبقى $rate% مهما سحبت قبلها (إلا إذا اللعبة تعلن ضمان)."
        )
        if (budget > 0 && spent >= budget) lines.add("⛔ وصلت حدك. وقف هسه.")
        info.text = lines.joinToString("\n")
    }
    fun pull(count: Int) {
        put("total", get("total") + count)
        put("since", get("since") + count)
        put("spent", get("spent") + count * get("price"))
        show()
    }
    show()
    root.addView(info)
    root.row(tile("سحبت 1", active = true) { pull(1) }, tile("سحبت 10", active = true) { pull(10) })
    root.row(
        tile("طلعت الجائزة") { put("since", 0); show() },
        tile("تصفير") { put("total", 0); put("since", 0); put("spent", 0); show() }
    )
    root.slider("النسبة المعلنة (بالألف)", 1, 100, get("rate", 10)) { put("rate", it); show() }
    root.slider("سعر السحبة", 0, 1000, get("price")) { put("price", it); show() }
    root.slider("حدك الأعلى (0 = بدون)", 0, 50000, get("budget")) { put("budget", it); show() }
    return scroll(root)
}
