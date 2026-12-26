package com.myspace.games

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

/** شاشة التحسين: اختيار، تطبيق، ثم تأكد من النظام إن الإعداد انحفظ فعلاً. */
fun Context.boostView(): View {
    val store = GameStore(this)
    val games = store.installedApps().filter { it.pkg in store.saved() }
    val root = LinearLayout(this)
    root.orientation = LinearLayout.VERTICAL
    root.layoutDirection = View.LAYOUT_DIRECTION_RTL
    root.setPadding(dp(12), dp(8), dp(12), dp(24))
    var index = 0
    var scale = 100
    var fps = 0
    var fast = false
    var status = ""
    val top = Tools.rates(this).lastOrNull() ?: 60
    val caps = Boost.FPS.filter { it <= top }
    val modern = Build.VERSION.SDK_INT >= 33

    fun row(vararg views: View) {
        val line = LinearLayout(this)
        views.forEach {
            val p = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            p.setMargins(dp(4), dp(4), dp(4), dp(4))
            line.addView(it, p)
        }
        root.addView(line)
    }

    fun card(text: String, color: Int = Color.WHITE) = label(text, 14f, color).also {
        it.gravity = Gravity.CENTER
        it.background = rounded(TILE, 14, 0x33FFFFFF)
        it.setPadding(dp(8), dp(12), dp(8), dp(12))
    }

    fun draw() {
        root.removeAllViews()
        root.addView(label("التحسين", 20f, accentColor))
        if (games.isEmpty()) {
            root.addView(card("أضف لعبة من «ألعابي» أولاً"))
            return
        }
        val game = games[index]
        val measured = store.prefs.getInt("fps_${game.pkg}", 0)
        row(
            card(if (measured > 0) "$measured\nفريمات آخر لعب" else "--\nالفريمات تنقاس وأنت تلعب"),
            card("${Math.round(Tools.display(this).refreshRate)}Hz\nالشاشة (تدعم $top)"),
            card("${Tools.battery(this).temp}°\nالحرارة"),
            card("${Tools.memory(this).percent}%\nالذاكرة")
        )
        val ready = Shell.ready()
        if (!ready) root.addView(card("شغّل Shizuku أولاً حتى يشتغل التحسين", 0xFFFFCC66.toInt()))
        if (!modern) root.addView(card("الدقة والفريمات تحتاج أندرويد 13 أو أحدث", 0xFFFFCC66.toInt()))

        row(tile("اللعبة: ${game.name}  ‹ غيّر ›") {
            index = (index + 1) % games.size
            status = ""
            fast = store.config(games[index].pkg).maxHz
            draw()
        })
        root.addView(label("دقة اللعبة", 13f))
        row(*Boost.SCALES.map { value ->
            tile("$value%", active = scale == value, enabled = ready && modern) { scale = value; draw() }
        }.toTypedArray())
        root.addView(label("حد الفريمات", 13f))
        row(*caps.map { value ->
            tile(if (value == 0) "بدون" else "$value", active = fps == value, enabled = ready && modern) { fps = value; draw() }
        }.toTypedArray())
        row(tile(if (fast) "✓ أعلى تحديث شاشة أثناء اللعب" else "أعلى تحديث شاشة أثناء اللعب", active = fast, enabled = ready) {
            fast = !fast
            draw()
        })

        row(tile("موافق، طبّق", active = true, enabled = ready, icon = "bolt") {
            store.save(game.pkg, store.config(game.pkg).copy(maxHz = fast))
            val screen = if (fast) "✓ الشاشة ترتفع لـ ${top}Hz من تشغّل اللعبة من هنا" else "• تحديث الشاشة: تلقائي"
            if (!modern) {
                status = screen
                draw()
            } else {
                status = "دا أطبّق..."
                draw()
                Boost.apply(this, game.pkg, scale, fps) { ok, out ->
                    if (!ok) {
                        status = "✗ ما انطبق: $out"
                        draw()
                    } else {
                        // نقرأ من النظام نفسه، ونسد اللعبة حتى تاخذ الإعداد من تنفتح
                        Shell.run("am force-stop ${game.pkg}; device_config get game_overlay ${game.pkg}") { _, saved ->
                            status = if (saved.contains(Boost.overlay(scale, fps))) {
                                "✓ تم التحسين: النظام حفظ الإعداد\n$screen\nاللعبة ممكن تتجاهله، قارن الفريمات بعد ما تلعب"
                            } else "✗ النظام ما حفظ الإعداد على هذا الجهاز"
                            draw()
                        }
                    }
                }
            }
        })
        if (status.isNotEmpty()) root.addView(card(status, if (status.startsWith("✓")) 0xFF55CC77.toInt() else Color.WHITE))
        row(
            tile("شغّل اللعبة", icon = "screen") {
                if (!play(this, store, game.pkg)) {
                    Toast.makeText(this, "امنح صلاحية الظهور فوق التطبيقات من «الصلاحيات»", Toast.LENGTH_LONG).show()
                }
            },
            tile("رجّع الأصل", enabled = ready, icon = "refresh") {
                fast = false
                store.save(game.pkg, store.config(game.pkg).copy(maxHz = false))
                Boost.reset(this, game.pkg) { ok, out ->
                    status = if (ok) "رجعت اللعبة لأصلها" else "✗ ما رجعت: $out"
                    draw()
                }
            }
        )
    }

    if (games.isNotEmpty()) fast = store.config(games[0].pkg).maxHz
    draw()
    return ScrollView(this).also { it.addView(root) }
}
