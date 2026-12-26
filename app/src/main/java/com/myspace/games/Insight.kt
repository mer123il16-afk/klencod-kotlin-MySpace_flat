package com.myspace.games

import kotlin.math.abs
import kotlin.math.ceil

/** يتوقع السخونة من سرعة ارتفاع الحرارة بآخر 5 دقايق. */
class Heat {
    private val samples = ArrayDeque<Pair<Long, Double>>()

    fun add(second: Long, temp: Double) {
        samples.addLast(second to temp)
        while (second - samples.first().first > 300) samples.removeFirst()
    }

    fun reset() = samples.clear()

    /** دقائق تقريبية حتى توصل الحد، أو null إذا ماكو ارتفاع واضح. */
    fun minutesTo(limit: Double = 42.0): Int? {
        if (samples.size < 2) return null
        val (t0, c0) = samples.first()
        val (t1, c1) = samples.last()
        if (t1 - t0 < 180 || c1 - c0 < 1.0 || c1 >= limit) return null
        return ceil((limit - c1) * (t1 - t0) / (c1 - c0) / 60).toInt()
    }
}

/** ثبات الاتصال من آخر 12 قياس. القياس الفاشل null. */
class Net {
    private val results = ArrayDeque<Int?>()

    fun add(ms: Int?) {
        results.addLast(ms)
        if (results.size > 12) results.removeFirst()
    }

    fun reset() = results.clear()

    fun verdict(): String? {
        if (results.size < 6) return null
        val ok = results.filterNotNull()
        if (results.size - ok.size >= 2) return "متقطع"
        if (ok.zipWithNext { a, b -> abs(a - b) }.average() > 30) return "متذبذب"
        return if (ok.average() > 150) "بطيء" else "مستقر"
    }
}

/** فحص قبل اللعب: يرجع التنبيهات، والقائمة الفارغة يعني جاهز. */
object Ready {
    fun check(level: Int, charging: Boolean, temp: Double, ramPercent: Int, freeGb: Double): List<String> =
        listOfNotNull(
            if (level < 20 && !charging) "البطارية $level% بس، اشحن" else null,
            if (temp >= 39) "الموبايل حار ($temp°)، خليه يبرد" else null,
            if (ramPercent >= 85) "الذاكرة ممتلئة $ramPercent%، فعّل تنظيف الخلفية" else null,
            if (freeGb < 2) "التخزين قليل، فرّغ مساحة" else null
        )
}
