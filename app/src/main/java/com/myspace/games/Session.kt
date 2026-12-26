package com.myspace.games

/** أرقام الجلسة من قراءات البطارية، تحسب بس وقت اللعب. */
class Session {
    var seconds = 0L
        private set
    var used = 0
        private set
    var maxTemp = 0.0
        private set
    var charged = false
        private set
    private var last: Int? = null
    val temps = mutableListOf<Int>()

    fun tick() {
        seconds++
    }

    fun sample(level: Int, temp: Double, charging: Boolean) {
        if (charging) charged = true
        last?.let { if (!charging && level < it) used += it - level }
        last = level
        if (temp > maxTemp) maxTemp = temp
        temps.add(Math.round(temp).toInt())
        // الجلسة الطويلة نخفف نقاطها للنص
        if (temps.size > 120) temps.indices.reversed().forEach { if (it % 2 == 1) temps.removeAt(it) }
    }

    /** طلعت من اللعبة: الصرف برة ما ينحسب عليها. */
    fun pause() {
        last = null
    }

    /** دقائق اللعب الباقية تقريباً، أو null إذا القراءات ما تكفي. */
    fun remaining(level: Int): Int? =
        if (charged || used < 2 || seconds < 300) null else (level * seconds / used / 60).toInt()

    fun summary(level: Int): String {
        val drain = if (charged) "انشحن الموبايل فما انحسب الصرف" else "صرفت البطارية $used%"
        val left = remaining(level)?.let { "\nيكفيك تقريباً $it دقيقة لعب" } ?: ""
        return "مدة اللعب ${seconds / 60} دقيقة\n$drain\nأعلى حرارة $maxTemp°$left"
    }
}
