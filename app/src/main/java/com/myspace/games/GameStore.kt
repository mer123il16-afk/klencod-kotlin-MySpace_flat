package com.myspace.games

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable

data class AppInfo(val pkg: String, val name: String, val icon: Drawable)

/** إعدادات محفوظة لكل لعبة. */
data class GameConfig(
    val note: String = "",
    val mode: Int = 0,
    val crosshair: Boolean = false,
    val shape: Int = 0,
    val color: Int = 0,
    val size: Int = 24,
    val dnd: Boolean = false
)

val MODE_NAMES = listOf("الأصلي", "16:10", "3:2", "4:3 (آيباد)")
val MODE_RATIOS = listOf(0.0, 1.6, 1.5, 4.0 / 3)

class GameStore(private val context: Context) {
    val prefs = context.getSharedPreferences("games", Context.MODE_PRIVATE)

    fun saved(): Set<String> = prefs.getStringSet("list", emptySet())!!.toSet()

    fun add(pkg: String) = prefs.edit().putStringSet("list", saved() + pkg).apply()

    fun remove(pkg: String) = prefs.edit().putStringSet("list", saved() - pkg).apply()

    fun config(pkg: String) = GameConfig(
        prefs.getString("note_$pkg", "")!!,
        prefs.getInt("mode_$pkg", 0),
        prefs.getBoolean("cross_$pkg", false),
        prefs.getInt("shape_$pkg", 0),
        prefs.getInt("color_$pkg", 0),
        prefs.getInt("size_$pkg", 24),
        prefs.getBoolean("dnd_$pkg", false)
    )

    fun save(pkg: String, c: GameConfig) = prefs.edit()
        .putString("note_$pkg", c.note)
        .putInt("mode_$pkg", c.mode)
        .putBoolean("cross_$pkg", c.crosshair)
        .putInt("shape_$pkg", c.shape)
        .putInt("color_$pkg", c.color)
        .putInt("size_$pkg", c.size)
        .putBoolean("dnd_$pkg", c.dnd)
        .apply()

    fun installedApps(): List<AppInfo> {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(query, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map {
                AppInfo(
                    it.activityInfo.packageName,
                    it.loadLabel(pm).toString(),
                    it.loadIcon(pm)
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun launch(pkg: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }
}
