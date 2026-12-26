package com.myspace.games

/** سجل جلسة واحدة. */
data class Record(
    val time: Long, val pkg: String, val seconds: Long,
    val used: Int, val maxTemp: Double, val temps: List<Int>
) {
    fun encode() = "$time|$pkg|$seconds|$used|$maxTemp|${temps.joinToString(",")}"

    companion object {
        fun decode(line: String): Record? {
            val p = line.split("|")
            if (p.size != 6) return null
            return Record(
                p[0].toLongOrNull() ?: return null, p[1],
                p[2].toLongOrNull() ?: return null, p[3].toIntOrNull() ?: return null,
                p[4].toDoubleOrNull() ?: return null,
                p[5].split(",").mapNotNull { it.toIntOrNull() }
            )
        }
    }
}

object History {
    private const val LIMIT = 60
    private const val WEEK_MS = 7 * 24 * 3600_000L

    /** يضيف السجل، وإذا نفس الجلسة موجودة يحدثها. */
    fun add(all: String, record: Record): String =
        (list(all).filter { it.time != record.time } + record)
            .takeLast(LIMIT).joinToString("\n") { it.encode() }

    fun list(all: String) = all.split("\n").mapNotNull { Record.decode(it) }

    /** مجموع ثواني كل لعبة بآخر 7 أيام، الأكثر أولاً. */
    fun weekly(records: List<Record>, now: Long): List<Pair<String, Long>> =
        records.filter { now - it.time <= WEEK_MS }
            .groupBy { it.pkg }
            .map { (pkg, list) -> pkg to list.sumOf { it.seconds } }
            .sortedByDescending { it.second }
}

object Rank {
    fun points(aim: Int, reaction: Int, track: Int) =
        aim + (if (reaction > 0) maxOf(0, (500 - reaction) / 10) else 0) + track / 2

    fun title(points: Int) = when {
        points < 25 -> "مبتدئ"
        points < 55 -> "لاعب"
        points < 90 -> "محترف"
        else -> "أسطورة"
    }

    fun accuracy(hits: Int, misses: Int) = if (hits + misses == 0) 0 else hits * 100 / (hits + misses)
}

object NetTest {
    fun report(results: List<Int?>): String {
        val ok = results.filterNotNull()
        if (ok.isEmpty()) return "ماكو اتصال"
        val jitter = if (ok.size < 2) 0 else ok.zipWithNext { a, b -> kotlin.math.abs(a - b) }.average().toInt()
        val lost = results.size - ok.size
        val verdict = when {
            lost > 0 -> "متقطع، الأفضل لا تدخل ماتش"
            jitter > 30 -> "متذبذب"
            ok.average() > 150 -> "بطيء"
            else -> "زين للعب"
        }
        return "المعدل ${ok.average().toInt()}ms • التذبذب ${jitter}ms • الضايع $lost من ${results.size}\n$verdict"
    }
}

/** حساب احتمالات السحب من النسبة المعلنة. ما يغير أي شي باللعبة. */
object PullMath {
    /** احتمال تطلع الجائزة مرة على الأقل خلال n سحبة، بالمية. */
    fun chance(ratePercent: Double, pulls: Int): Double =
        (1 - Math.pow(1 - ratePercent / 100, pulls.toDouble())) * 100

    /** كم سحبة حتى يوصل الاحتمال للهدف. */
    fun pullsFor(ratePercent: Double, targetPercent: Double): Int =
        Math.ceil(Math.log(1 - targetPercent / 100) / Math.log(1 - ratePercent / 100)).toInt()
}
